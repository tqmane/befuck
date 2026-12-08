package dev.tqmane.befuck.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.RectF
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import kotlin.math.abs

/** Direction locks before interception: vertical motion and multi-touch never change camera sides. */
internal class CameraSwipeFrame(
    context: Context,
    private val canSwipe: () -> Boolean,
    private val swipe: (Boolean) -> Unit,
) : FrameLayout(context) {
    private val slop = ViewConfiguration.get(context).scaledTouchSlop * 2
    private val pageGapPx = ExpressiveUi.dp(context, 16)
    private val minFlingVelocity = maxOf(
        ViewConfiguration.get(context).scaledMinimumFlingVelocity.toFloat() * 4f,
        ExpressiveUi.dp(context, 320).toFloat(),
    )
    private var pageViews: List<View> = emptyList()
    private var currentIndex = 0
    internal var pageOffset: Float = 0f
        private set
    private var animator: ValueAnimator? = null
    private var velocityTracker: VelocityTracker? = null
    private var downX = 0f
    private var downY = 0f
    private var dragStartOffset = 0f
    private var dragAnchorX = 0f
    private var direction = 0
    private var multiple = false
    private var movedDuringDrag = false
    private var onDragStart: () -> Unit = {}
    private var onOffsetChanged: (Float, Boolean) -> Unit = { _, _ -> }
    private var onSettled: (Int) -> Unit = {}

    init {
        clipChildren = true
        clipToPadding = true
    }

    fun bindPages(
        views: List<View>,
        initialIndex: Int,
        onDragStart: () -> Unit = {},
        onOffsetChanged: (Float, Boolean) -> Unit = { _, _ -> },
        onSettled: (Int) -> Unit = {},
    ) {
        this.pageViews = views
        this.onDragStart = onDragStart
        this.onOffsetChanged = onOffsetChanged
        this.onSettled = onSettled
        jumpToPage(initialIndex)
    }

    fun jumpToPage(targetIndex: Int) {
        cancelAnimation()
        currentIndex = targetIndex.coerceIn(0, (pageViews.size - 1).coerceAtLeast(0))
        pageOffset = currentIndex.toFloat()
        applyPagePositions(draggingOrAnimating = false)
        onSettled(currentIndex)
    }

    fun animateToPage(targetIndex: Int) {
        val bounded = targetIndex.coerceIn(0, (pageViews.size - 1).coerceAtLeast(0))
        currentIndex = bounded
        animator?.cancel()
        animator = null
        val start = pageOffset
        val end = bounded.toFloat()
        val distance = abs(end - start)
        if (pageViews.isEmpty() || width <= 0 || distance < 0.001f || !ValueAnimator.areAnimatorsEnabled()) {
            pageOffset = end
            applyPagePositions(draggingOrAnimating = false)
            onSettled(bounded)
            return
        }
        val anim = ValueAnimator.ofFloat(start, end).apply {
            duration = 160L + (distance.coerceAtMost(1f) * 120L).toLong()
            interpolator = PathInterpolator(0.22f, 1f, 0.36f, 1f)
            addUpdateListener {
                pageOffset = it.animatedValue as Float
                applyPagePositions(draggingOrAnimating = true)
            }
            addListener(object : AnimatorListenerAdapter() {
                private var cancelled = false
                override fun onAnimationCancel(animation: Animator) { cancelled = true }
                override fun onAnimationEnd(animation: Animator) {
                    if (animator === animation) animator = null
                    if (!cancelled) {
                        pageOffset = end
                        applyPagePositions(draggingOrAnimating = false)
                        onSettled(bounded)
                    }
                }
            })
        }
        animator = anim
        anim.start()
    }

    fun cancelAnimation() {
        animator?.cancel()
        animator = null
        recycleVelocityTracker()
    }

    private fun stride(): Float = (width + pageGapPx).coerceAtLeast(1).toFloat()

    private fun applyPagePositions(draggingOrAnimating: Boolean) {
        if (pageViews.isEmpty()) return
        val step = stride()
        pageViews.forEachIndexed { index, view ->
            val delta = index - pageOffset
            view.translationX = delta * step
            view.visibility = if (abs(delta) < 1f || index == currentIndex) View.VISIBLE else View.INVISIBLE
        }
        onOffsetChanged(pageOffset, draggingOrAnimating)
    }

    private fun recycleVelocityTracker() {
        velocityTracker?.recycle()
        velocityTracker = null
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        applyPagePositions(draggingOrAnimating = direction == 1 || animator?.isRunning == true)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        applyPagePositions(draggingOrAnimating = direction == 1 || animator?.isRunning == true)
    }

    override fun onDetachedFromWindow() {
        cancelAnimation()
        super.onDetachedFromWindow()
    }

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                direction = 0
                multiple = false
                movedDuringDrag = false
                recycleVelocityTracker()
                velocityTracker = VelocityTracker.obtain().also { it.addMovement(event) }
                if (animator?.isRunning == true && canSwipe()) {
                    animator?.cancel()
                    animator = null
                    dragStartOffset = pageOffset
                }
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                multiple = true
                direction = -1
                recycleVelocityTracker()
            }
            MotionEvent.ACTION_MOVE -> {
                velocityTracker?.addMovement(event)
                if (!canSwipe() || multiple || event.pointerCount != 1) return false
                val x = abs(event.x - downX)
                val y = abs(event.y - downY)
                if (direction == 0 && maxOf(x, y) > slop) direction = if (x > y * 1.3f) 1 else -1
                if (direction == 1) {
                    animator?.cancel()
                    animator = null
                    dragStartOffset = pageOffset
                    dragAnchorX = event.x
                    onDragStart()
                    parent?.requestDisallowInterceptTouchEvent(true)
                    return true
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                recycleVelocityTracker()
                if (direction != 1 && pageViews.isNotEmpty() && abs(pageOffset - currentIndex) > 0.001f && animator == null) {
                    animateToPage(currentIndex)
                }
            }
        }
        return false
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        velocityTracker?.addMovement(event)
        if (event.pointerCount > 1) multiple = true
        when (event.actionMasked) {
            MotionEvent.ACTION_POINTER_DOWN -> {
                multiple = true
                direction = 0
                movedDuringDrag = false
                recycleVelocityTracker()
                parent?.requestDisallowInterceptTouchEvent(false)
                if (pageViews.isNotEmpty()) animateToPage(currentIndex)
            }
            MotionEvent.ACTION_MOVE -> {
                if (!multiple && direction == 1 && canSwipe() && pageViews.size > 1 && width > 0) {
                    movedDuringDrag = true
                    val dx = event.x - dragAnchorX
                    val rawOffset = dragStartOffset - dx / stride()
                    val maxIndex = (pageViews.size - 1).toFloat()
                    pageOffset = when {
                        rawOffset < 0f -> (rawOffset * 0.25f).coerceAtLeast(-0.14f)
                        rawOffset > maxIndex -> maxIndex + ((rawOffset - maxIndex) * 0.25f).coerceAtMost(0.14f)
                        else -> rawOffset
                    }
                    applyPagePositions(draggingOrAnimating = true)
                }
            }
            MotionEvent.ACTION_UP -> {
                val xVelocity = velocityTracker?.let { it.computeCurrentVelocity(1000); it.xVelocity } ?: 0f
                recycleVelocityTracker()
                val distance = if (movedDuringDrag) event.x - dragAnchorX else event.x - downX
                val threshold = maxOf(
                    ExpressiveUi.dp(context, 32).toFloat(),
                    minOf(ExpressiveUi.dp(context, 80).toFloat(), width * .22f),
                )
                if (!multiple && direction == 1 && canSwipe()) {
                    val swipeLeft: Boolean? = when {
                        abs(xVelocity) >= minFlingVelocity && abs(distance) > slop / 2f -> xVelocity < 0f
                        abs(distance) >= threshold -> distance < 0f
                        else -> null
                    }
                    val canMove = swipeLeft != null && (pageViews.isEmpty() ||
                        (swipeLeft && currentIndex + 1 < pageViews.size) || (!swipeLeft && currentIndex > 0))
                    if (canMove) {
                        swipe(swipeLeft!!)
                    } else if (pageViews.isNotEmpty()) {
                        animateToPage(currentIndex)
                    }
                } else if (pageViews.isNotEmpty()) {
                    animateToPage(currentIndex)
                }
                direction = 0
                movedDuringDrag = false
                parent?.requestDisallowInterceptTouchEvent(false)
            }
            MotionEvent.ACTION_CANCEL -> {
                recycleVelocityTracker()
                direction = 0
                multiple = true
                movedDuringDrag = false
                parent?.requestDisallowInterceptTouchEvent(false)
                if (pageViews.isNotEmpty()) animateToPage(currentIndex)
            }
        }
        return true
    }
}

/** Fit-center by default. Zoom/pan stays within the photo and never leaks a pinch into paging. */
internal class PreviewPhotoView(context: Context) : androidx.appcompat.widget.AppCompatImageView(context) {
    private val transform = Matrix()
    private var bitmap: Bitmap? = null
    private var zoom = 1f
    val isZoomed: Boolean get() = zoom > 1.01f
    private var x = 0f; private var y = 0f
    private val scale = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            if (bitmap == null || !detector.scaleFactor.isFinite()) return false
            val next = (zoom * detector.scaleFactor).coerceIn(1f, 5f)
            transform.postScale(next / zoom, next / zoom, detector.focusX, detector.focusY)
            zoom = next; clamp(); parent?.requestDisallowInterceptTouchEvent(true); return true
        }
    })
    private val gestures = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(event: MotionEvent) = true
        override fun onSingleTapConfirmed(event: MotionEvent): Boolean { performClick(); return true }
        override fun onDoubleTap(event: MotionEvent): Boolean {
            if (bitmap == null) return true
            if (isZoomed) fit() else { transform.postScale(3f, 3f, event.x, event.y); zoom = 3f; clamp() }
            return true
        }
    })
    init { scaleType = ScaleType.MATRIX; isClickable = true }
    fun display(value: Bitmap?) { bitmap = value; if (value == null) setImageDrawable(null) else setImageBitmap(value); fit() }
    fun resetZoom() { if (isZoomed) fit() }
    private fun fit() {
        zoom = 1f; transform.reset()
        bitmap?.let {
            if (width > 0 && height > 0) {
                val dw = drawable?.intrinsicWidth?.takeIf { value -> value > 0 } ?: it.width
                val dh = drawable?.intrinsicHeight?.takeIf { value -> value > 0 } ?: it.height
                val factor = minOf(width.toFloat() / dw, height.toFloat() / dh)
                transform.setScale(factor, factor)
                transform.postTranslate((width - dw * factor) / 2, (height - dh * factor) / 2)
            }
        }
        imageMatrix = transform
    }
    private fun clamp() {
        val image = bitmap ?: return
        val dw = drawable?.intrinsicWidth?.takeIf { it > 0 } ?: image.width
        val dh = drawable?.intrinsicHeight?.takeIf { it > 0 } ?: image.height
        val bounds = RectF(0f, 0f, dw.toFloat(), dh.toFloat()).also { transform.mapRect(it) }
        val dx = when { bounds.width() <= width -> width / 2f - bounds.centerX(); bounds.left > 0 -> -bounds.left; bounds.right < width -> width - bounds.right; else -> 0f }
        val dy = when { bounds.height() <= height -> height / 2f - bounds.centerY(); bounds.top > 0 -> -bounds.top; bounds.bottom < height -> height - bounds.bottom; else -> 0f }
        transform.postTranslate(dx, dy); imageMatrix = transform
    }
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) { super.onSizeChanged(w, h, oldw, oldh); fit() }
    override fun onTouchEvent(event: MotionEvent): Boolean {
        scale.onTouchEvent(event); gestures.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> { x = event.x; y = event.y; parent?.requestDisallowInterceptTouchEvent(isZoomed) }
            MotionEvent.ACTION_MOVE -> {
                if (!scale.isInProgress && event.pointerCount == 1 && isZoomed) { transform.postTranslate(event.x - x, event.y - y); clamp() }
                x = event.x; y = event.y
            }
            MotionEvent.ACTION_POINTER_UP -> {
                val remaining = if (event.actionIndex == 0) 1 else 0
                x = event.getX(remaining); y = event.getY(remaining)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> parent?.requestDisallowInterceptTouchEvent(false)
        }
        return true
    }
    override fun performClick(): Boolean { super.performClick(); return true }
}
