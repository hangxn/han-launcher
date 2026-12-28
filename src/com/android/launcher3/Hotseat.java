/*
 * Copyright (C) 2011 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.launcher3;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewDebug;
import android.view.ViewGroup;
import android.widget.FrameLayout;

/**
 * View class that represents the bottom row of the home screen.
 */
public class Hotseat extends CellLayout implements Insettable {

    // Ratio of empty space, qsb should take up to appear visually centered.
    public static final float QSB_CENTER_FACTOR = .325f;

    @ViewDebug.ExportedProperty(category = "launcher")
    private boolean mHasVerticalHotseat;
    private Workspace<?> mWorkspace;
    private boolean mSendTouchToWorkspace;

    private final View mQsb;
    private Rect mLastInsets;
    private Drawable mDockBackground;
    private com.example.liquidglass.LiquidGlassView mDockGlass;

    public Hotseat(Context context) {
        this(context, null);
    }

    public Hotseat(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public Hotseat(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);

        // Han Launcher v2.3: real liquid-glass dock pill as a background
        // sibling (index 0, non-touchable). Icons are NOT wrapped: CellLayout
        // drag/drop assumes the icon container is a direct child.
        try {
            mDockGlass = new com.example.liquidglass.LiquidGlassView(context);
            mDockGlass.setClickable(false);
            mDockGlass.setFocusable(false);
            addView(mDockGlass, 0);
        } catch (Throwable t) {
            mDockGlass = null; // drawable fallback in dispatchDraw
        }
        mQsb = LayoutInflater.from(context).inflate(R.layout.search_container_hotseat, this, false);
        addView(mQsb);
        // Han Launcher v2.1: NO background on the whole hotseat. The hotseat
        // view spans icons + QSB space + nav inset, so a full-view glass
        // background became a tall empty pill (v2.0.0 screenshot bug). The
        // iPhone-style dock pill is drawn in dispatchDraw around the icon
        // row only; the Google search pill below it is HanSearchBar.
    }

    /**
     * Returns orientation specific cell X given invariant order in the hotseat
     */
    public int getCellXFromOrder(int rank) {
        return mHasVerticalHotseat ? 0 : rank;
    }

    /**
     * Returns orientation specific cell Y given invariant order in the hotseat
     */
    public int getCellYFromOrder(int rank) {
        return mHasVerticalHotseat ? (getCountY() - (rank + 1)) : 0;
    }

    public void resetLayout(boolean hasVerticalHotseat) {
        removeAllViewsInLayout();
        if (mDockGlass != null && mDockGlass.getParent() == null) {
            addView(mDockGlass, 0);
        }
        if (mQsb.getParent() == null) {
            addView(mQsb);
        }
        mHasVerticalHotseat = hasVerticalHotseat;
        DeviceProfile dp = mActivity.getDeviceProfile();
        resetCellSize(dp);
        if (hasVerticalHotseat) {
            setGridSize(1, dp.numShownHotseatIcons);
        } else {
            setGridSize(dp.numShownHotseatIcons, 1);
        }
    }

    @Override
    public void setInsets(Rect insets) {
        mLastInsets = new Rect(insets);
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) getLayoutParams();
        DeviceProfile grid = mActivity.getDeviceProfile();
        boolean showQsb = app.lws.launcherc.han.HanPrefs.INSTANCE
                .googleSearchEnabled(getContext());

        if (grid.isVerticalBarLayout()) {
            mQsb.setVisibility(View.GONE);
            lp.height = ViewGroup.LayoutParams.MATCH_PARENT;
            if (grid.isSeascape()) {
                lp.gravity = Gravity.LEFT;
                lp.width = grid.hotseatBarSizePx + insets.left;
            } else {
                lp.gravity = Gravity.RIGHT;
                lp.width = grid.hotseatBarSizePx + insets.right;
            }
        } else {
            mQsb.setVisibility(showQsb ? View.VISIBLE : View.GONE);
            lp.gravity = Gravity.BOTTOM;
            lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
            lp.height = grid.hotseatBarSizePx;
        }

        Rect padding = grid.getHotseatLayoutPadding(getContext());
        if (!grid.isVerticalBarLayout()) {
            // Han Launcher v2.2: own explicit geometry. Root causes of the
            // v2.1 screenshot bug: qsb_widget_height was 0dp in the base, so
            // DeviceProfile reserved no QSB height and the search pill was
            // measured 0px tall (invisible), while hotseat padding math
            // (bottom space 48dp, QSB space 0) put the icon row where the
            // dock pill rect did not hug it, clipping the dock icons.
            // Layout top->bottom: [Google search pill] gap [dock pill]
            // bottom pad. The icon CellLayout container sits inside the
            // dock pill; dispatchDraw reads its real bounds.
            float density = getResources().getDisplayMetrics().density;
            int searchH = showQsb ? Math.round(52f * density) : 0;
            int gap = showQsb ? Math.round(8f * density) : 0;
            int dockPad = Math.round(6f * density);
            int bottomPad = Math.round(10f * density);
            lp.height = searchH + gap + grid.hotseatCellHeightPx
                    + 2 * dockPad + bottomPad;
            padding.top = searchH + gap + dockPad;
            padding.bottom = dockPad + bottomPad;
        }
        setPadding(padding.left, padding.top, padding.right, padding.bottom);
        setLayoutParams(lp);
        InsettableFrameLayout.dispatchInsets(this, insets);
        invalidate();
    }

    /** Re-apply dock/search-bar state after returning from Han settings. */
    public void refreshHanDock() {
        mDockBackground = null;
        if (mDockGlass != null) {
            boolean useGlass = app.lws.launcherc.han.HanLiquidGlass.INSTANCE
                    .configure(mDockGlass, 30f);
            mDockGlass.setVisibility(useGlass
                    && app.lws.launcherc.han.HanPrefs.INSTANCE
                            .dockBorderEnabled(getContext())
                    ? View.VISIBLE : View.GONE);
            if (useGlass) {
                mDockGlass.setBackground(null);
            }
        }
        if (mQsb instanceof app.lws.launcherc.han.HanSearchBar) {
            ((app.lws.launcherc.han.HanSearchBar) mQsb).refreshGlass();
        }
        if (mLastInsets != null && mActivity != null) {
            setInsets(mLastInsets);
        }
        invalidate();
    }

    /**
     * iPhone-style floating dock: a liquid-glass pill hugging the icon row
     * (or column in landscape), side margins, icons centered inside. Drawn
     * behind the children; touch/drag/drop are untouched because the
     * CellLayout geometry does not change.
     */
    @Override
    protected void dispatchDraw(Canvas canvas) {
        DeviceProfile dp = mActivity != null ? mActivity.getDeviceProfile() : null;
        boolean borderOn = app.lws.launcherc.han.HanPrefs.INSTANCE
                .dockBorderEnabled(getContext());
        boolean glassSibling = mDockGlass != null
                && mDockGlass.getVisibility() == View.VISIBLE;
        if (borderOn && dp != null && getWidth() > 0 && getHeight() > 0) {
            if (mDockBackground == null) {
                mDockBackground = app.lws.launcherc.han.HanGlass.INSTANCE
                        .background(getContext(), 30f, 1f);
            }
            float density = getResources().getDisplayMetrics().density;
            int side = Math.round(12f * density);
            int pad = Math.round(6f * density);
            // Pill hugs the REAL icon container bounds, so icons are always
            // fully inside and vertically centered in every mode/grid.
            View icons = getShortcutsAndWidgets();
            Rect pill = new Rect();
            if (dp.isVerticalBarLayout()) {
                pill.set(Math.max(0, icons.getLeft() - pad), side,
                        Math.min(getWidth(), icons.getRight() + pad),
                        getHeight() - side);
            } else {
                pill.set(side, Math.max(0, icons.getTop() - pad),
                        getWidth() - side,
                        Math.min(getHeight(), icons.getBottom() + pad));
            }
            if (pill.width() > 0 && pill.height() > 0) {
                if (glassSibling) {
                    if (mDockGlass.getLeft() != pill.left
                            || mDockGlass.getTop() != pill.top
                            || mDockGlass.getRight() != pill.right
                            || mDockGlass.getBottom() != pill.bottom) {
                        mDockGlass.layout(pill.left, pill.top, pill.right, pill.bottom);
                    }
                } else {
                    mDockBackground.setBounds(pill);
                    mDockBackground.draw(canvas);
                }
            }
        }
        super.dispatchDraw(canvas);
    }

    public void setWorkspace(Workspace<?> w) {
        mWorkspace = w;
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        // We allow horizontal workspace scrolling from within the Hotseat. We do this by delegating
        // touch intercept the Workspace, and if it intercepts, delegating touch to the Workspace
        // for the remainder of the this input stream.
        int yThreshold = getMeasuredHeight() - getPaddingBottom();
        if (mWorkspace != null && ev.getY() <= yThreshold) {
            mSendTouchToWorkspace = mWorkspace.onInterceptTouchEvent(ev);
            return mSendTouchToWorkspace;
        }
        return false;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        // See comment in #onInterceptTouchEvent
        if (mSendTouchToWorkspace) {
            final int action = event.getAction();
            switch (action & MotionEvent.ACTION_MASK) {
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    mSendTouchToWorkspace = false;
            }
            return mWorkspace.onTouchEvent(event);
        }
        // Always let touch follow through to Workspace.
        return false;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);

        DeviceProfile dp = mActivity.getDeviceProfile();
        int width = dp.hotseatQsbWidth;
        if (width == 0) {
            width = getShortcutsAndWidgets().getMeasuredWidth() - dp.hotseatQsbHeight / 2;
        }
        // Han Launcher: search pill aligns with the dock pill (12dp sides).
        int maxWidth = getMeasuredWidth()
                - Math.round(24f * getResources().getDisplayMetrics().density);
        if (maxWidth > 0 && width > maxWidth) {
            width = maxWidth;
        }
        // v2.2: explicit 52dp. dp.hotseatQsbHeight came from
        // qsb_widget_height=0dp in the base, which made the pill invisible.
        int searchH = Math.round(52f * getResources().getDisplayMetrics().density);
        mQsb.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(searchH, MeasureSpec.EXACTLY));
        if (mDockGlass != null) {
            mDockGlass.measure(
                    MeasureSpec.makeMeasureSpec(getMeasuredWidth(), MeasureSpec.AT_MOST),
                    MeasureSpec.makeMeasureSpec(getMeasuredHeight(), MeasureSpec.AT_MOST));
        }
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);

        int qsbMeasuredWidth = mQsb.getMeasuredWidth();
        int left;
        DeviceProfile dp = mActivity.getDeviceProfile();
        if (dp.isQsbInline) {
            int qsbSpace = dp.hotseatBorderSpace;
            left = Utilities.isRtl(getResources()) ? r - getPaddingRight() + qsbSpace
                    : l + getPaddingLeft() - qsbMeasuredWidth - qsbSpace;
        } else {
            left = (r - l - qsbMeasuredWidth) / 2;
        }
        int right = left + qsbMeasuredWidth;

        if (dp.isQsbInline) {
            int bottom = b - t - dp.getQsbOffsetY();
            int top = bottom - mQsb.getMeasuredHeight();
            mQsb.layout(left, top, right, bottom);
        } else {
            // v2.2: search pill sits ABOVE the dock pill, aligned to the
            // same 12dp side margins, never overlapping the icon row.
            float density = getResources().getDisplayMetrics().density;
            int side = Math.round(12f * density);
            int gap = Math.round(8f * density);
            int dockPad = Math.round(6f * density);
            int searchH = mQsb.getMeasuredHeight();
            int dockTop = getShortcutsAndWidgets().getTop() - dockPad;
            int searchBottom = dockTop - gap;
            int searchTop = Math.max(0, searchBottom - searchH);
            mQsb.layout(side, searchTop, (r - l) - side, searchTop + searchH);
        }
    }

    /**
     * Sets the alpha value of just our ShortcutAndWidgetContainer.
     */
    public void setIconsAlpha(float alpha) {
        getShortcutsAndWidgets().setAlpha(alpha);
    }

    /**
     * Sets the alpha value of just our QSB.
     */
    public void setQsbAlpha(float alpha) {
        mQsb.setAlpha(alpha);
    }

    public float getIconsAlpha() {
        return getShortcutsAndWidgets().getAlpha();
    }

    /**
     * Returns the QSB inside hotseat
     */
    public View getQsb() {
        return mQsb;
    }

}
