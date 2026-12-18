package com.example.ui.ime;

import android.accessibilityservice.AccessibilityService;
import android.graphics.Rect;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;


import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

// Adapted from SynthAi d901b3e, computer/donors/synthia58/android-host.
public final class SynthiaAccessibilityService extends AccessibilityService {
    private static volatile SynthiaAccessibilityService instance;

    public static SynthiaAccessibilityService getInstance() {
        return instance;
    }

    @Override
    protected void onServiceConnected() {
        instance = this;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Prism requests a snapshot only from the HANDS panel. Never retain event text.
    }

    @Override
    public void onInterrupt() {
    }

    @Override
    public boolean onUnbind(android.content.Intent intent) {
        instance = null;
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        instance = null;
        super.onDestroy();
    }

    static final class Item {
        final String label, key;
        final boolean click, scroll;
        final int windowId;
        Item(AccessibilityNodeInfo n, String path) {
            windowId = n.getWindowId();
            Rect bounds = new Rect();
            n.getBoundsInScreen(bounds);
            String text = n.getText() == null ? "" : n.getText().toString().trim();
            if (text.isEmpty() && n.getContentDescription() != null)
                text = n.getContentDescription().toString().trim();
            label = text.isEmpty() ? String.valueOf(n.getClassName()) + " " + bounds.toShortString() : text;
            click = n.isEnabled() && n.isClickable();
            scroll = n.isEnabled() && n.isScrollable();
            key = n.getWindowId() + "/" + path + "/" + n.getViewIdResourceName()
                    + "/" + bounds.toShortString() + "/" + label;
        }
    }

    private static final class Entry {
        final AccessibilityNodeInfo node;
        final String path;
        Entry(AccessibilityNodeInfo node, String path) { this.node = node; this.path = path; }
    }

    private AccessibilityNodeInfo targetRoot(String pkg) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null || pkg.isEmpty() || pkg.equals(getPackageName())
                || !pkg.contentEquals(String.valueOf(root.getPackageName()))) return null;
        AccessibilityNodeInfo focus = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (root.isPassword() || (focus != null && focus.isPassword())) return null;
        return root;
    }

    List<Item> screenSnapshot(String pkg) {
        List<Item> items = new java.util.ArrayList<>();
        walk(pkg, items, null, 0);
        return items;
    }

    boolean act(String pkg, Item item, int action) {
        return item != null && walk(pkg, null, item, action);
    }

    boolean back(String pkg, int windowId) {
        AccessibilityNodeInfo root = targetRoot(pkg);
        return root != null && root.getWindowId() == windowId && performGlobalAction(GLOBAL_ACTION_BACK);
    }

    // Resolve again before acting. Never replay a coordinate over a different window.
    private boolean walk(String pkg, List<Item> out, Item wanted, int action) {
        AccessibilityNodeInfo root = targetRoot(pkg);
        if (root == null) return false;
        Deque<Entry> queue = new ArrayDeque<>();
        queue.add(new Entry(root, "r"));
        int seen = 0;
        while (!queue.isEmpty() && seen++ < 350) {
            Entry entry = queue.removeFirst();
            AccessibilityNodeInfo node = entry.node;
            if (node.isPassword() || !pkg.equals(String.valueOf(node.getPackageName()))) continue;
            if (node.isVisibleToUser() && !node.isEditable()) {
                Item item = new Item(node, entry.path);
                if (out != null && (item.scroll || item.click || node.getText() != null
                        || node.getContentDescription() != null)) out.add(item);
                if (wanted != null && wanted.key.equals(item.key)) {
                    boolean allowed = action == AccessibilityNodeInfo.ACTION_CLICK ? item.click :
                            item.scroll && (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
                            || action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD);
                    return allowed && node.performAction(action);
                }
            }
            for (int i = 0; i < node.getChildCount() && seen + queue.size() < 350; i++) {
                AccessibilityNodeInfo child = node.getChild(i);
                if (child != null) queue.addLast(new Entry(child, entry.path + "." + i));
            }
        }
        return false;
    }
}
