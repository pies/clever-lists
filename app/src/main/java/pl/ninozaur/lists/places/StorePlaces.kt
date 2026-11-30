package pl.ninozaur.lists.places

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import pl.ninozaur.lists.App
import pl.ninozaur.lists.MainActivity
import pl.ninozaur.lists.R
import pl.ninozaur.lists.data.ItemEntity
import pl.ninozaur.lists.data.Repository
import pl.ninozaur.lists.data.StoreEntity
import pl.ninozaur.lists.data.StorePlaceEntity
import pl.ninozaur.lists.smart.Chains
import pl.ninozaur.lists.smart.StoreKind
import pl.ninozaur.lists.ui.placeOf

/**
 * Remembered store places: where the user said they were in one of their stores. Each is a
 * geofence; staying in one a minute brings a notification of what's to buy there.
 */
object StorePlaces {
  private const val TAG = "CleverPlaces"
  /** How near counts as being in the store, in metres (geofences work poorly below ~100 m). */
  const val RADIUS = 120f
  /** How long after asking (or knowing) which store we're in not to ask again. */
  const val ASK_GAP = 3 * 60 * 60 * 1000L
  /** At most one notification a store in this long. */
  private const val NOTIFY_GAP = 3 * 60 * 60 * 1000L
  private const val CHANNEL = "stores"

  fun hasLocation(context: Context) = granted(context, Manifest.permission.ACCESS_FINE_LOCATION) ||
    granted(context, Manifest.permission.ACCESS_COARSE_LOCATION)
  fun hasBackground(context: Context) = Build.VERSION.SDK_INT < 29 || granted(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION)
  fun hasNotifications(context: Context) = Build.VERSION.SDK_INT < 33 || granted(context, Manifest.permission.POST_NOTIFICATIONS)
  private fun granted(context: Context, p: String) = ContextCompat.checkSelfPermission(context, p) == PackageManager.PERMISSION_GRANTED

  /** Where the phone is now, or null without permission or a fix within 10 s. */
  @SuppressLint("MissingPermission")
  suspend fun here(context: Context): Location? {
    if (!hasLocation(context)) return null
    val client = LocationServices.getFusedLocationProviderClient(context)
    val token = CancellationTokenSource()
    return runCatching {
      withTimeoutOrNull(10_000) {
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, token.token).await()
      } ?: client.lastLocation.await()?.takeIf { System.currentTimeMillis() - it.time < 5 * 60_000 }
    }.onFailure { Log.w(TAG, "no location", it) }.getOrNull().also { token.cancel() }
  }

  /** The remembered place [at] is in, if any. */
  fun placeAt(places: List<StorePlaceEntity>, at: Location): StorePlaceEntity? = places
    .map { p -> p to FloatArray(1).also { Location.distanceBetween(at.latitude, at.longitude, p.lat, p.lng, it) }[0] }
    .filter { (_, d) -> d <= RADIUS + at.accuracy.coerceAtMost(100f) }
    .minByOrNull { it.second }?.first

  /** Remembers that the store is here, and watches for coming back to it. */
  suspend fun remember(context: Context, repo: Repository, storeId: Long, at: Location) {
    val places = repo.dao.places()
    // Already known here (perhaps as another store, which this answer corrects).
    placeAt(places, at)?.let { repo.dao.deletePlace(it.id) }
    repo.dao.insertPlace(StorePlaceEntity(storeId = storeId, lat = at.latitude, lng = at.longitude))
    sync(context, repo)
  }

  /** Registers a geofence for every remembered place (needs location "all the time"). */
  @SuppressLint("MissingPermission")
  suspend fun sync(context: Context, repo: Repository) {
    val client = LocationServices.getGeofencingClient(context)
    runCatching { client.removeGeofences(pendingIntent(context)).await() }
    val places = repo.dao.places()
    if (places.isEmpty() || !hasLocation(context) || !hasBackground(context) || !repo.prefs.storeNotifications) return
    val fences = places.take(100).map { p ->
      Geofence.Builder().setRequestId("place-${p.id}")
        .setCircularRegion(p.lat, p.lng, RADIUS)
        .setExpirationDuration(Geofence.NEVER_EXPIRE)
        .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_DWELL)
        .setLoiteringDelay(60_000)
        .setNotificationResponsiveness(60_000)
        .build()
    }
    // No initial trigger: right after remembering a store we're already shopping in it.
    val request = GeofencingRequest.Builder().setInitialTrigger(0).addGeofences(fences).build()
    runCatching { client.addGeofences(request, pendingIntent(context)).await() }
      .onSuccess { Log.i(TAG, "watching ${fences.size} places") }
      .onFailure { Log.w(TAG, "geofences failed", it) }
  }

  private fun pendingIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
    context, 0, Intent(context, GeofenceReceiver::class.java),
    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
  )

  /** What can be bought in [store]: items put in it, and items for its kind of shop that aren't
   *  put in another store ("Biedronka": its items and the grocery store's). */
  fun itemsFor(store: StoreEntity, stores: List<StoreEntity>, items: List<ItemEntity>): List<ItemEntity> {
    val byId = stores.associateBy { it.id }
    val kind = Chains.byId(store.chain)?.kind ?: StoreKind.GROCERY
    return items.filter { placeOf(it.storeId, it.category, byId).let { p -> p == store.id || p == kind.id } }
  }

  /** On arriving at a remembered store: a notification of what to buy there. */
  suspend fun arrived(context: Context, repo: Repository, placeId: Long) {
    if (!repo.prefs.storeNotifications) return
    val place = repo.dao.place(placeId) ?: return
    val store = repo.dao.store(place.storeId) ?: return
    val now = System.currentTimeMillis()
    if (now - repo.prefs.lastNotified(store.id) < NOTIFY_GAP) return
    val items = itemsFor(store, repo.dao.stores(), repo.dao.openShoppingItems())
    Log.i(TAG, "at ${store.name}: ${items.size} to buy")
    if (items.isEmpty() || !hasNotifications(context)) return
    repo.prefs.setNotified(store.id, now)
    repo.prefs.lastStoreAsk = now  // we know where we are
    notify(context, store, items)
  }

  private fun notify(context: Context, store: StoreEntity, items: List<ItemEntity>) {
    val nm = context.getSystemService(NotificationManager::class.java)
    nm.createNotificationChannel(NotificationChannel(CHANNEL, context.getString(R.string.channel_stores), NotificationManager.IMPORTANCE_DEFAULT))
    val open = Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_LIST, items.first().listId)
      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    val names = items.joinToString(", ") { it.name }
    val n = NotificationCompat.Builder(context, CHANNEL)
      .setSmallIcon(R.drawable.ic_launcher_monochrome)
      .setContentTitle(context.getString(R.string.at_store, store.name))
      .setContentText(context.resources.getQuantityString(R.plurals.to_buy_n, items.size, items.size) + ": " + names)
      .setStyle(NotificationCompat.BigTextStyle().bigText(names))
      .setContentIntent(PendingIntent.getActivity(context, store.id.toInt(), open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
      .setAutoCancel(true)
      .build()
    runCatching { nm.notify(1000 + store.id.toInt(), n) }
  }
}

/** Geofence events: staying in a remembered store. */
class GeofenceReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val event = GeofencingEvent.fromIntent(intent) ?: return
    if (event.hasError()) return
    val ids = event.triggeringGeofences.orEmpty().mapNotNull { it.requestId.removePrefix("place-").toLongOrNull() }
    val repo = (context.applicationContext as App).repo
    val done = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try { ids.forEach { StorePlaces.arrived(context, repo, it) } } finally { done.finish() }
    }
  }
}

/** Geofences are lost on reboot and app updates: set them again. */
class PlacesBootReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val repo = (context.applicationContext as App).repo
    val done = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try { StorePlaces.sync(context, repo) } finally { done.finish() }
    }
  }
}
