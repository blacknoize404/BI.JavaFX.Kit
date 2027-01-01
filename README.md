# BI.JavaFX.Kit

A small user interface kit for JavaFX: one stylesheet with dark and light palettes, cards, time charts that leave
unmeasured time blank, loading skeletons, short animations and a few helpers that keep the interface responsive.
It was split out of [Pingmaster](https://github.com/blacknoize404/Pingmaster) and follows the same visual rules as
Ulexite and Commandia. It is the Java module `bi.javafx.kit` and needs Java 27 and JavaFX 27.

## Look

`kit.css` holds the rules and uses colours by name (`-surface-1`, `-text-0`, `-accent-fill`…). A palette defines the
names: the two included, or your own with the same ones, so an application keeps its brand colour. Changing the theme
only swaps the palette.

```java
Kit.install();                 // once, on the JavaFX thread: loads the font and follows the reduced motion setting
Kit.style(scene, true);        // kit.css and the dark palette
```

Style classes: `card`, `card-title`, `card-value`, `button-primary`, `button-ghost`, `button-danger`, `hint`,
`section-caption`, `page-title`, `segment` (flat tabs), `category`, `search-field`, `data-table`, `flat-scroll`, and for
a window with its own frame `shell`, `shell-bar`, `caption-button`, `sidebar`, `nav-item` and `section-panel`.

## Charts

- **`RangeChart`**: a measure over time, as a band from the minimum to the maximum of each slot with the average on top.
  **Where nothing was measured the line stops and the space stays blank**, instead of joining both ends with values that
  nobody measured. A slot that was tried and failed (`NaN` average) also cuts the line. Slots can be marked, and the mark is stronger the larger the share of the slot it stands for: a lone failure is faint, a full outage is not. It can draw
  another period dashed over the same hours, and the cursor snaps to real data.
  Other measures can go over it as plain lines (`setLines`), and the cursor puts a dot on every line it crosses. In
  compact mode (`setCompact`) it drops the hours and the maximum and shows the reading as a tooltip, for widgets and
  cards. A chart that moves on its own can scroll what is drawn without redrawing it (`scrollTo`), and keep its scale
  unless something does not fit or much room is left over (`setStableScale`).
- **`GapAreaChart`** and **`GapLineChart`**: JavaFX's `AreaChart` and `LineChart`, used the same way (also from FXML),
  that cut the line where two points of a series are further apart than `gap` (in X axis units). Each stretch is filled
  down to the base on its own, so the time in between stays blank. With `gap` at zero they behave like the originals.
- **`StatCard`**: the card of a measure, with its minimum, average and maximum, the comparison line and its chart.
- **`Sparkline`**: a small chart without axes for a card, a panel or a bar: one or more lines on the same scale, filled or
  not, with a dashed limit and marks. It breaks at gaps and failures too. Colours come from the theme or from `setPaints`.
- **`StackedBars`**: bars made of several parts, upright over time or, with `horizontal`, a ranking with the first on top.
  A bar without values keeps its empty slot. Also from FXML.

```java
StatCard card = new StatCard("Latency", "Min", "Average", "Max");
card.chart().setFormats(ms -> Math.round(ms) + " ms", time -> clock(time), "now");
card.chart().setData(new RangeChart.Series(from, to, 60_000, points), null);
card.setNumbers("31 ms", "48 ms", "190 ms");
```

## Responsiveness

- **`Skeletons`** and **`Motion`**: the outline of what is loading, and short entrances and resizes that respect the
  system's reduced motion setting.
- **`GradualAttach`**: puts a large view in the window a few controls per frame. Build it on another thread, then attach
  it like this, and the window never freezes. Do not call `applyCss` on another thread: it disturbs the visible window.
- **`LatestOnly`**: takes to the interface only the last value of a measure that arrives from other threads, so the
  backlog after the computer wakes up is painted once.

## License

Apache License 2.0. See [LICENSE](LICENSE). The DM Sans font is under the SIL Open Font License 1.1.
