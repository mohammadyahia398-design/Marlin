package com.marlin.app

import android.view.MotionEvent
import android.view.View
import androidx.compose.ui.geometry.Offset
import androidx.input.motionprediction.MotionEventPredictor

/**
 * Feeds touch events to the system motion predictor.
 * [delta] = where the finger is expected to be a moment from now, minus where it is now (window pixels).
 */
object Prediction {
    private var predictor: MotionEventPredictor? = null

    var delta: Offset = Offset.Zero
        private set

    fun attach(view: View) {
        predictor = MotionEventPredictor.newInstance(view)
    }

    fun feed(ev: MotionEvent) {
        val p = predictor ?: return
        p.record(ev)
        if (ev.actionMasked != MotionEvent.ACTION_MOVE || ev.pointerCount != 1) {
            delta = Offset.Zero
            return
        }
        val predicted = p.predict()
        if (predicted == null) {
            delta = Offset.Zero
        } else {
            delta = Offset(predicted.x - ev.x, predicted.y - ev.y)
            predicted.recycle()
        }
    }
}
