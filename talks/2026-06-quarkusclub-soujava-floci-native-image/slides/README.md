# Slides

Two decks for the same talk:

- `index.html` reveal.js deck (primary). Self-contained except reveal.js, loaded from CDN (needs internet at view time). Assets live in `./assets`.
- `original.html` the original hand-rolled deck. Uses the same `./assets`.

## View

```bash
# From this slides folder
npx serve .          # or: python3 -m http.server 8000
```

Then open the printed URL. Or just open `index.html` directly in a browser.

## reveal.js keys

- Arrows or Space: next / previous
- Esc or o: overview
- s: speaker notes
- f: fullscreen

## Export to PDF

Open the reveal.js deck with `?print-pdf` and print to PDF (Landscape, no margins, background graphics on):

```
index.html?print-pdf  ->  Print  ->  Save as PDF
```
