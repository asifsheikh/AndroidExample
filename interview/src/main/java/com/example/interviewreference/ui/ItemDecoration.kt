package com.example.interviewreference.ui

import android.graphics.Rect
import android.view.View
import androidx.recyclerview.widget.RecyclerView

/**
 * --- SENIOR ANDROID INTERVIEW REFERENCE: RECYCLERVIEW ITEMDECORATION ---
 *
 * This decoration adds spacing (offsets) between items in a RecyclerView.
 * Key Concepts:
 * 1. ItemDecoration: Decouples item spacing, margins, and dividers from cell layouts.
 * 2. Offset calculations: How to add spacing without bloating the XML layout files.
 */
class SpacingItemDecoration(
    private val spacingPx: Int
) : RecyclerView.ItemDecoration() {

    /**
     * Determines offsets for each individual cell item.
     * This acts like setting margins dynamically.
     */
    override fun getItemOffsets(
        outRect: Rect,
        view: View,
        parent: RecyclerView,
        state: RecyclerView.State
    ) {
        val position = parent.getChildAdapterPosition(view)
        
        // Apply top margin to all items
        outRect.top = spacingPx
        
        // Apply left and right margins to all items
        outRect.left = spacingPx
        outRect.right = spacingPx

        // Apply bottom margin ONLY to the last item to prevent double margins between items
        val totalCount = state.itemCount
        if (position == totalCount - 1) {
            outRect.bottom = spacingPx
        } else {
            outRect.bottom = 0
        }
    }

    /**
     * --- INTERVIEW DISCUSSION: ITEMDECORATION INTERVIEW QUESTIONS ---
     *
     * 1. Why use ItemDecoration instead of setting layout margins directly in XML?
     *    - Reusability: By separating layout spacing from the card view layout, the card layout remains
     *      clean, simple, and reusable in other places (like Detail screens or ViewPager layouts) where
     *      different spacing might be required.
     *    - Edge Handling: If you set `layout_marginTop` on every card in XML, the top card will have top space,
     *      and middle cards will have space, but handling dynamic lists with bottom margins on the last item
     *      becomes messy. ItemDecoration has access to the full list state and positions, making edge adjustments simple.
     *    - Performance: Drawing dividers (using `onDraw` or `onDrawOver` inside ItemDecoration) is much cheaper
     *      than nesting divider View elements inside layout hierarchies, keeping layouts flatter.
     *
     * 2. What are the key callbacks in ItemDecoration?
     *    - `getItemOffsets`: Modifies spacing around each item view.
     *    - `onDraw`: Draws content onto the canvas BEFORE the item views are drawn. Useful for background grids or dividers.
     *    - `onDrawOver`: Draws content onto the canvas AFTER the item views are drawn. Useful for overlays, headers, or watermarks.
     */
}
