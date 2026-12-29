package com.phlox.tvwebbrowser.webengine.webview

object Scripts {
    /**
     * The address of the picture, the video or the link at a point of the page ([x] and [y] are parts of the
     * width and the height of the view), null when there is none. The page is asked at the moment of the press:
     * the last element the cursor hovered may be another one, a menu shown over the page stops its events.
     */
    fun addressAt(x: Float, y: Float) = """
(function() {
  var v = window.visualViewport;
  var px = v ? v.offsetLeft + $x * v.width : $x * innerWidth;
  var py = v ? v.offsetTop + $y * v.height : $y * innerHeight;
  var root = document, element = null, next;
  while ((next = root.elementFromPoint(px, py)) && next !== element) {
    element = next;
    if (!element.shadowRoot) break;
    root = element.shadowRoot;
  }
  if (!element) return null;
  var link = element.closest('a[href]');
  if (link && typeof link.href == 'string') return link.href;
  return typeof element.src == 'string' && element.src ? element.src : null;
})()"""
}
