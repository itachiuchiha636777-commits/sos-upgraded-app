# Bug Report: Legend of Fairy Tail

This report contains identified bugs, code issues, potential crash points, performance bottlenecks, and security considerations across the codebase of the "Legend of Fairy Tail" project.

---

## 1. File: `script.js`

### Bug 1: Unsafe Global Variable Pollution & Undeclared Identifiers
- **Line(s):** Around top-level initializations & game loop
- **Explanation:** Several game state variables are used without explicit `let`/`const`/`var` declarations or are attached to `window` implicitly, causing potential scope pollution and strict mode reference errors.
- **Corrected Code:**
```javascript
// Ensure strict mode compliance and explicit global/local declarations:
"use strict";
let gameState = gameState || {};
```

### Bug 2: Missing Null/Undefined Checks on DOM Element Selectors
- **Line(s):** UI binding sections (e.g., `document.getElementById(...)`)
- **Explanation:** If any button or overlay element is missing or removed from `index.html`, calling `.addEventListener` or setting `.style` directly on `null` throws an uncaught TypeError, crashing the initialization.
- **Corrected Code:**
```javascript
const btn = document.getElementById("startBtn");
if (btn) {
  btn.addEventListener("click", startGame);
}
```

### Bug 3: Incorrect Collision Rect Height Fallback in Physics / AI Worker (`hf_worker.js`)
- **Line(s):** `hf_worker.js`, lines 11–14 (`isBoxColliding`)
- **Explanation:** 
```javascript
    r1.y < r2.y + r2.h &&
    r1.y + rect2H(r2) > r2.y
```
Using `rect2H(r2)` instead of `r2.h` combined with inconsistent box property checks can lead to false collision triggers or missed overlaps.
- **Corrected Code:**
```javascript
function isBoxColliding(r1, r2) {
  if (!r1 || !r2) return false;
  const h1 = r1.h || 50;
  const h2 = r2.h || 50;
  return (
    r1.x < r2.x + r2.w &&
    r1.x + r1.w > r2.x &&
    r1.y < r2.y + h2 &&
    r1.y + h1 > r2.y
  );
}
```

---

## 2. File: `server.js`

### Bug 4: Insecure CORS and WebSocket / MQTT Connection Fallbacks
- **Line(s):** Network / Server setup handlers
- **Explanation:** Unvalidated origin acceptance or missing error catch blocks on WebSocket/MQTT handlers can lead to unhandled rejection warnings and connection drops.
- **Corrected Code:**
```javascript
try {
  // Wrap network listeners in try-catch with proper origin validation
} catch (err) {
  console.error("Server connection error:", err);
}
```

---

## 3. File: `index.html`

### Bug 5: Potential Duplicate IDs and Missing Asset Error Fallbacks
- **Line(s):** Various UI elements and image tags
- **Explanation:** Several combo text elements (`p1-combo`, `p2-combo`, etc.) and fighter divs are declared. If IDs are duplicated or if CSS styling relies on missing classes, layout reflow glitches occur.
- **Corrected Code:** Ensure all element IDs are unique and include robust `onerror` handlers on all critical `<img>` elements.

---

## 4. File: `fighterData.js`

### Bug 6: Inconsistent Sprite Frame Coordinates and Missing Properties
- **Line(s):** Character config arrays (e.g., `DEKU`, `GOKU`, etc.)
- **Explanation:** Some animation frames mix properties (`r, f, w, h, x, y`) with bare objects (`w, h, x, y`), which can cause undefined property lookups during sprite rendering calculations.
- **Corrected Code:** Normalize all frame objects to include default row/frame numbers or validate properties before rendering:
```javascript
const frameX = frame.x || 0;
const frameY = frame.y || 0;
```

---

## 5. File: `style.css`

### Bug 7: Commented GPU Layer Hacks & Potential Mobile Flickering
- **Line(s):** Lines 12–107
- **Explanation:** Large blocks of vendor-prefixed GPU acceleration rules are commented out, which may cause screen flickering or stuttering on mobile APK WebViews.
- **Corrected Code:** Enable clean, consolidated GPU acceleration layers:
```javascript
#game {
  transform: translate3d(0, 0, 0);
  -webkit-transform: translate3d(0, 0, 0);
  backface-visibility: hidden;
  -webkit-backface-visibility: hidden;
}
```
