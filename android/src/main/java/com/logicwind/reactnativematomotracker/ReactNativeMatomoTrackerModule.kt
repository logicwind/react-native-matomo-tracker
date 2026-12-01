package com.logicwind.reactnativematomotracker

import android.annotation.SuppressLint
import android.app.Application
import android.content.ContentValues.TAG
import android.content.Context
import android.content.pm.PackageInfo
import android.os.Build
import android.util.Log
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactContextBaseJavaModule
import com.facebook.react.bridge.ReactMethod
import com.facebook.react.bridge.ReadableArray
import com.facebook.react.bridge.ReadableMap
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.matomo.sdk.Matomo
import org.matomo.sdk.TrackMe
import org.matomo.sdk.Tracker
import org.matomo.sdk.TrackerBuilder
import org.matomo.sdk.extra.TrackHelper
import org.matomo.sdk.dispatcher.DispatcherFactory
import timber.log.Timber
import java.net.URL
import java.net.URLEncoder
import java.util.Objects


class ReactNativeMatomoTrackerModule(reactContext: ReactApplicationContext) :
  ReactContextBaseJavaModule(reactContext) {

  private val mMatomoTracker: Matomo? = Matomo.getInstance(reactContext)

  private var tracker: Tracker? = null
  private val client = OkHttpClient()
  private var authToken: String? = null
  private var site_Id: String = ""
  private var context:ReactApplicationContext  = reactContext
  // Max age (ms) of offline-cached events, set only through setOfflineCacheAge.
  // null = not set, so the Matomo SDK default (24h) is left untouched.
  private var offlineCacheAgeMs: Long? = null
  // Max size (bytes) of the offline cache, set only through setOfflineCacheSize.
  // null = not set, so the Matomo SDK default (4 MB) is left untouched.
  private var offlineCacheSizeBytes: Long? = null

  override fun getName(): String {
    return NAME
  }

  @Synchronized
  fun setTracker(uri:String,siteId: Int) {
    if (tracker == null) {
      try {
        // The SDK's EventDiskCache reads the cache age and size once, while the tracker is
        // being built. Apply them from inside the dispatcher factory so they take effect on
        // this launch, not only on the next one.
        mMatomoTracker?.let { matomo ->
          val baseFactory = matomo.dispatcherFactory
          matomo.dispatcherFactory = DispatcherFactory { newTracker ->
            offlineCacheAgeMs?.let { newTracker.offlineCacheAge = it }
            offlineCacheSizeBytes?.let { newTracker.offlineCacheSize = it }
            baseFactory.build(newTracker)
          }
        }
        tracker = TrackerBuilder.createDefault(uri, siteId)
          .build(mMatomoTracker)
        Log.e(TAG, "initialized successfully! ${tracker}")

      } catch (e: Exception) {
        Log.e(TAG, "An error occurred: ${e.message}")
      }
    }
  }

  @ReactMethod
  fun startSession() {
    tracker?.startNewSession()
  }

  @ReactMethod
  fun createTracker(uri:String,siteId:Int,token:String) {
    authToken = token;

    if (uri.isEmpty() &&  siteId <= 0) {
      Log.e("createTracker", "baseURL and siteId is empty or undefined");
    }
    else if(uri.isEmpty()){
      Log.e("createTracker", "baseURL is empty or undefined");
    }
    else if(siteId <= 0){
      Log.e("createTracker", "siteId is empty or undefined");
    }
    else{
      site_Id = siteId.toString();
      setTracker(uri,siteId)
    }
  }

  @ReactMethod
  fun trackScreen(screenName:String,title:String,dimensions:ReadableArray?=null) {
    if (tracker != null) {
      val trackBuilder = TrackHelper.track(baseTrackMe())
      trackActionCustomDimension(dimensions,trackBuilder)
      trackBuilder.screen(screenName).title(title).with(tracker)
    }
  }

  @ReactMethod
  fun trackEvent(category:String,action:String,name:String,value:Float,dimensions:ReadableArray?=null) {
    if (tracker != null) {
      val trackBuilder = TrackHelper.track(baseTrackMe())
      trackActionCustomDimension(dimensions,trackBuilder)
      trackBuilder.event(category, action).name(name).value(value).with(tracker)
    }
  }
  @ReactMethod
  fun trackDispatch() {
    if (tracker != null) {
      tracker?.dispatch()
    }
  }


  @ReactMethod
  fun trackOutlink(url:String,dimensions: ReadableArray?=null) {
    val validUrl = URL(url)
    if (tracker != null) {
      val trackBuilder = TrackHelper.track(baseTrackMe())
      trackActionCustomDimension(dimensions,trackBuilder)
      trackBuilder
        .outlink(validUrl)
        .with(tracker);
    }
  }

  @ReactMethod
  fun trackSearch(keyword:String,dimensions: ReadableArray?=null) {
    if (tracker != null) {
      val trackBuilder = TrackHelper.track(baseTrackMe())
      trackActionCustomDimension(dimensions,trackBuilder)
      trackBuilder
      .search(keyword)
      .with(tracker);
    }
  }

  @ReactMethod
  fun trackImpression(contentName:String,dimensions: ReadableArray?=null) {
    if (tracker != null) {
      val trackBuilder = TrackHelper.track(baseTrackMe())
      trackActionCustomDimension(dimensions,trackBuilder)
      trackBuilder
        .impression(contentName)
        .with(tracker);
    }
  }


  @ReactMethod
  fun trackInteraction(contentName:String,contentInteraction:String,dimensions: ReadableArray?=null) {
    if (tracker != null) {
      val trackBuilder = TrackHelper.track(baseTrackMe())
      trackActionCustomDimension(dimensions,trackBuilder)
      trackBuilder
        .interaction(contentName, contentInteraction)
        .with(tracker)
    }
  }

  @ReactMethod
  fun trackDownload(category: String,action: String,url: String,dimensions: ReadableArray?=null) {
    if (tracker != null) {
      val trackBuilder = TrackHelper.track(baseTrackMe())
      trackActionCustomDimension(dimensions,trackBuilder)
      trackBuilder.event(category, action).name(url).with(tracker);
      trackBuilder.download().with(tracker);
    }
  }

  @ReactMethod
  fun setUserId(id:String) {
    if (tracker != null) {
      tracker?.setUserId(id);
    }
  }

  @ReactMethod
  fun trackScreens(dimensions: ReadableArray?=null) {
    if (tracker != null) {
      val trackBuilder = TrackHelper.track(baseTrackMe())
      trackActionCustomDimension(dimensions,trackBuilder)
      trackBuilder.screens(Application()).with(tracker);
    }
  }

  @ReactMethod
  fun trackGoal(goalId:Int,revenue:Float,dimensions: ReadableArray?=null) {
    if (tracker != null) {
      val trackBuilder = TrackHelper.track(baseTrackMe())
      trackActionCustomDimension(dimensions,trackBuilder)
      trackBuilder.goal(goalId).revenue(revenue).with(tracker);
    }
  }

  @ReactMethod
  fun setVisitorId(visitorId:String) {
    if (tracker != null) {
      tracker?.setVisitorId(visitorId);
    }
  }

  /**
   * Sets the max age (ms) of offline-cached events. Call before createTracker for it to apply
   * on this launch; a later call is saved by the SDK and applies from the next launch.
   * Positive = drop older events, 0 = no limit, -1 = disable the offline cache.
   * Invalid values (NaN, infinite, below -1) are ignored.
   */
  @ReactMethod
  @Synchronized
  fun setOfflineCacheAge(ageMs: Double) {
    if (ageMs.isNaN() || ageMs.isInfinite() || ageMs < -1) {
      Log.e("setOfflineCacheAge", "Invalid ageMs: $ageMs, ignored")
      return
    }
    val value = ageMs.toLong()
    offlineCacheAgeMs = value
    tracker?.offlineCacheAge = value
  }

  /**
   * Sets the max size (bytes) of the offline cache. When it is full, the SDK deletes the
   * oldest cached events first. 0 = no limit. Invalid values (NaN, infinite, negative) are
   * ignored. Call before createTracker for it to apply on this launch; a later call is saved
   * by the SDK and applies from the next launch.
   */
  @ReactMethod
  @Synchronized
  fun setOfflineCacheSize(sizeBytes: Double) {
    if (sizeBytes.isNaN() || sizeBytes.isInfinite() || sizeBytes < 0) {
      Log.e("setOfflineCacheSize", "Invalid sizeBytes: $sizeBytes, ignored")
      return
    }
    val value = sizeBytes.toLong()
    offlineCacheSizeBytes = value
    tracker?.offlineCacheSize = value
  }

  @ReactMethod
  fun setLogger() {
    Timber.plant(Timber.DebugTree())
  }


  @ReactMethod
  fun disableTracking() {

    if (tracker != null) {
      tracker?.setOptOut(true);
    }
  }

  @ReactMethod
  fun enableTracking() {

    if (tracker != null) {
      tracker?.setOptOut(false);
    }
  }

  fun getUserAgent(context: ReactApplicationContext): String {
    val packageInfo: PackageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
    val appName = context.applicationInfo.loadLabel(context.packageManager).toString()
    val appVersion = packageInfo.versionName
    val userAgent = "Android/${Build.VERSION.RELEASE} (${Build.MODEL}; ${Build.MANUFACTURER}), MatomoTrackerSDK/4.2 $appName/$appVersion"

    return userAgent
  }

  @ReactMethod
  fun trackCampaign(title:String, campaignUrl: String,dimensions:ReadableArray?=null) {

    if (tracker != null) {
      val userAgent = getUserAgent(context)
      val baseUrl = tracker?.apiUrl

      var query = "idsite=${encode(site_Id)}" +
        "&rec=1" +
        "&url=${encode(campaignUrl)}" +
        "&action_name=${title}"

      if (dimensions!=null && dimensions.size() > 0) {
        for (i in 0 until dimensions.size()) {
          val dimension = dimensions.getMap(i)
          val key = dimension?.getString("key")
          val value = dimension?.getString("value")
          if (key != null && value != null) {
              query=query+"&dimension${key}=${value}"
          }
        }
      }

      query=query+ "&_id=${encode(tracker?.visitorId.toString())}"

      if (!authToken.isNullOrEmpty()) {
        query = query + "&token_auth=${encode(authToken!!)}"
      }

        try {
          val urlString = "$baseUrl?$query"
          val requestBody = "".toRequestBody(null)

          val request = Request.Builder()
            .url(urlString)
            .header("User-Agent",userAgent)
            .post(requestBody)
            .build()

          client.newCall(request).execute().use { response ->
            val responseCode = response.code
            println(" responseCode : "+ responseCode)
          }
        }catch (e:Exception){
          Log.e(TAG, "error : ${e.message}")
        }
    }
  }

  @ReactMethod
  fun trackCustomDimension(
    dimensions: ReadableArray?=null
  ) {

    val trackBuilder = TrackHelper.track(baseTrackMe())
    if ( dimensions!=null && dimensions.size() > 0) {
      for (i in 0 until dimensions.size()) {
        val dimension = dimensions.getMap(i)
        val key = dimension?.getString("key")
        val value = dimension?.getString("value")
        if (key != null && value != null) {
          val id = key.toIntOrNull()
          if (id != null) {
            trackBuilder.dimension(id,value)
            trackDispatch();
          } else {
            println("Key could not be converted to an Int")
          }
        }
      }
    }
    trackBuilder.screen("/customDimension").with(tracker)
  }

  @ReactMethod
  fun trackMedia(
    siteId: String,
    mediaId: String,
    mediaTitle: String,
    playerName: String,
    mediaType: String,
    mediaResource: String,
    mediaStatus: String,
    mediaLength:String,
    mediaProgress:String,
    mediaTTP: String,
    mediaWidth: String,
    mediaHeight: String,
    mediaSE: String,
    mediaFullScreen:String,
    actionDimensions: ReadableArray?=null
  ) {

    if(siteId.isNotEmpty() && tracker!=null){
      val trackBuilder = TrackHelper.track(baseTrackMe())
      trackActionCustomDimension(actionDimensions,trackBuilder)
      if(mediaStatus=="0") {
        trackBuilder.event(mediaType, "play").name(mediaTitle).with(tracker)
        trackDispatch()
      }
      if(mediaStatus==mediaLength && mediaStatus==mediaProgress) {
        trackBuilder.event(mediaType, "stop").name(mediaTitle).with(tracker)
        trackDispatch()
      }

      fun convertJsonString(jsonString: String): JSONObject? {
        return try {
          JSONObject(jsonString)
        } catch (e: Exception) {
          e.printStackTrace()
          null
        }
      }


      val baseUrl = tracker?.apiUrl
      val userAgent = getUserAgent(context)
      var query = "idsite=${encode(siteId)}" +
        "&rec=1" +
        "&r=${generateRandomNumber()}" +
        "&ma_id=${encode(mediaId)}" +
        "&ma_ti=${encode(mediaTitle)}" +
        "&ma_pn=${encode(playerName)}" +
        "&ma_mt=${encode(mediaType)}" +
        "&ma_re=${encode(mediaResource)}"+
        "&ma_st=${encode(mediaStatus)}"
        "&_id=${encode(tracker?.visitorId.toString())}"


      if(mediaLength.isNotEmpty()){
        query=query+ "&ma_le=${encode(mediaLength)}";
      }

      if(mediaProgress.isNotEmpty()){
        query=query+  "&ma_ps=${encode(mediaProgress)}";
      }

      if(mediaWidth.isNotEmpty()){
        query=query+ "&ma_w=${encode(mediaWidth)}";
      }

      if(mediaHeight.isNotEmpty()){
        query=query+  "&ma_h=${encode(mediaHeight)}";
      }

      if(mediaFullScreen.isNotEmpty()){
        query=query+ "&ma_fs=${encode(mediaFullScreen)}";
      }

      if(mediaSE.isNotEmpty()){
        query=query+  "&ma_se=${encode(mediaSE)}";
      }

      if(mediaTTP.isNotEmpty()){
        query=query+ "&ma_ttp=${encode(mediaTTP)}";
      }

      if (!authToken.isNullOrEmpty()) {
        query = query + "&token_auth=${encode(authToken!!)}"
      }

      try {
        val urlString = "$baseUrl?$query"
        val requestBody = "".toRequestBody(null)

        val request = Request.Builder()
          .url(urlString)
          .header("User-Agent",userAgent)
          .post(requestBody)
          .build()

        client.newCall(request).execute().use { response ->
          val responseCode = response.code
          println("responseCode : $responseCode")
        }
      }catch (e:Exception){
        Log.e(TAG, "error : ${e.message}")
      }
    }
  }

  fun trackActionCustomDimension(
    dimensions: ReadableArray?=null,
    matomoTracker: TrackHelper
  ): TrackHelper {
    if (dimensions!=null && dimensions.size() > 0) {
      for (i in 0 until dimensions.size()) {
        val dimension = dimensions.getMap(i)
        val key = dimension?.getString("key")
        val value = dimension?.getString("value")
        if (key != null && value != null) {
          val id = key.toIntOrNull()
          if (id != null) {
            matomoTracker.dimension(id,value)
          }
        }
      }
    }
    return matomoTracker;
  }

  private fun generateRandomNumber(): Long {
    return (Math.random() * Long.MAX_VALUE).toLong()
  }

  private fun encode(value: String): String {
    return URLEncoder.encode(value, "UTF-8")
  }

  private fun baseTrackMe(): TrackMe {
    val trackMe = TrackMe()
    if (!authToken.isNullOrEmpty()) {
      trackMe.set("token_auth", authToken)
    }
    return trackMe
  }


    companion object {
    const val NAME = "ReactNativeMatomoTracker"
  }
}
