package com.example.wear.data.health

import android.content.Context
import android.util.Log
import androidx.health.services.client.HealthServices
import androidx.health.services.client.MeasureCallback
import androidx.health.services.client.data.Availability
import androidx.health.services.client.data.DataPointContainer
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.DataTypeAvailability
import androidx.health.services.client.data.DeltaDataType
import androidx.health.services.client.data.HeartRateAccuracy
import androidx.health.services.client.unregisterMeasureCallback
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.runBlocking
import kotlin.math.roundToInt

private const val TAG = "HeartRateMeasureMgr"

sealed interface HeartRateMeasureEvent {
    data object Acquiring : HeartRateMeasureEvent
    data object Unavailable : HeartRateMeasureEvent
    data class Reading(
        val bpm: Int,
        val accuracyLabel: String,
        val timestampMillis: Long
    ) : HeartRateMeasureEvent
    data class Error(val message: String) : HeartRateMeasureEvent
}

/**
 * Battery-conscious on-demand heart rate measurement stream backed by Health Services MeasureClient.
 * Automatically unregisters the sensor callback when collection stops.
 */
class HeartRateMeasureManager(private val context: Context) {

    fun measureHeartRate(): Flow<HeartRateMeasureEvent> = callbackFlow {
        val measureClient = HealthServices.getClient(context).measureClient
        val callback = object : MeasureCallback {
            override fun onAvailabilityChanged(
                dataType: DeltaDataType<*, *>,
                availability: Availability
            ) {
                if (availability is DataTypeAvailability) {
                    when (availability) {
                        DataTypeAvailability.ACQUIRING -> trySend(HeartRateMeasureEvent.Acquiring)
                        DataTypeAvailability.UNAVAILABLE,
                        DataTypeAvailability.UNAVAILABLE_DEVICE_OFF_BODY ->
                            trySend(HeartRateMeasureEvent.Unavailable)
                        else -> Unit
                    }
                }
            }

            override fun onDataReceived(data: DataPointContainer) {
                val points = data.getData(DataType.HEART_RATE_BPM)
                val latest = points.maxByOrNull { it.timeDurationFromBoot } ?: return
                val bpm = latest.value.roundToInt()
                if (bpm <= 0) return
                val accuracy = when (latest.accuracy) {
                    HeartRateAccuracy.SensorStatus.ACCURACY_HIGH -> "HIGH"
                    HeartRateAccuracy.SensorStatus.ACCURACY_MEDIUM -> "MEDIUM"
                    HeartRateAccuracy.SensorStatus.ACCURACY_LOW -> "LOW"
                    HeartRateAccuracy.SensorStatus.NO_CONTACT -> "NO_CONTACT"
                    else -> "UNKNOWN"
                }
                trySend(
                    HeartRateMeasureEvent.Reading(
                        bpm = bpm,
                        accuracyLabel = accuracy,
                        timestampMillis = System.currentTimeMillis()
                    )
                )
            }
        }

        try {
            trySend(HeartRateMeasureEvent.Acquiring)
            measureClient.registerMeasureCallback(DataType.HEART_RATE_BPM, callback)
        } catch (e: Exception) {
            Log.e(TAG, "Unable to register MeasureCallback for heart rate", e)
            trySend(HeartRateMeasureEvent.Error(e.localizedMessage ?: "Heart rate sensor unavailable"))
            close()
            return@callbackFlow
        }

        awaitClose {
            runBlocking {
                try {
                    measureClient.unregisterMeasureCallback(DataType.HEART_RATE_BPM, callback)
                } catch (e: Exception) {
                    Log.w(TAG, "Error unregistering heart rate callback", e)
                }
            }
        }
    }
}
