# The emojis of karthu-fx

`MarkdownView` shows the emojis of this list as drawings of its own, the same on every system, and so
do the messages of a `ChatView`, the quotes of its replies and its reply bar. How they behave in a
text is described in [`components.md`](components.md), *Markdown*. The emoji picker of a
`ChatView`'s input offers every emoji of this list, in its order, with its drawing, its names and
its smileys (from 1.1.0-RC3, [`components.md`](components.md), *Chat*): an emoji added here shows up
there too. This page lists them and says how to change a drawing or add an emoji. No programming is
needed for either: a drawing is an SVG file, and a text file lists them.

## The set

A name is typed in colons, as on GitHub. A smiley of the column *Typed* stands on its own, with a
space, a punctuation mark or nothing beside it.

### Faces

| Emoji | Names | Typed |
|---|---|---|
| 🙂 | `:slightly_smiling_face:` | `:-)` `:)` |
| 😀 | `:grinning:` | `:-D` `:D` |
| 😃 | `:smiley:` | |
| 😄 | `:smile:` | |
| 😆 | `:laughing:` `:satisfied:` | |
| 😊 | `:blush:` | |
| 😂 | `:joy:` | |
| 😍 | `:heart_eyes:` | |
| 😉 | `:wink:` | `;-)` `;)` |
| 😘 | `:kissing_heart:` | `:-*` `:*` |
| 😎 | `:sunglasses:` | `8-)` |
| 😛 | `:stuck_out_tongue:` | `:-P` `:P` `:-p` `:p` |
| 😮 | `:open_mouth:` | `:-O` `:O` `:-o` `:o` |
| 😐 | `:neutral_face:` | `:-\|` `:\|` |
| 😕 | `:confused:` | `:-/` |
| 🙁 | `:slightly_frowning_face:` | `:-(` `:(` |
| 😞 | `:disappointed:` | |
| 😢 | `:cry:` | `:'-(` `:'(` |
| 😡 | `:rage:` `:pout:` | |
| 🤔 | `:thinking:` | |

### Symbols

| Emoji | Names | Typed |
|---|---|---|
| ❤️ | `:heart:` | `<3` |
| 👍 | `:+1:` `:thumbsup:` | |
| 👎 | `:-1:` `:thumbsdown:` | |
| ⭐ | `:star:` | |
| 🔥 | `:fire:` | |
| 🚀 | `:rocket:` | |
| 🎉 | `:tada:` | |
| 💡 | `:bulb:` | |
| ✅ | `:white_check_mark:` | |
| ❌ | `:x:` | |
| ⚠️ | `:warning:` | |
| ❓ | `:question:` | |
| ❗ | `:exclamation:` `:heavy_exclamation_mark:` | |
| 🔒 | `:lock:` | |

## The files

| What | Where |
|---|---|
| the drawings, one SVG file each, and the list `emojis.txt` | `karthu-fx-core/src/main/resources/org/karthu/fx/markdown/emoji/` |
| the text of the showcase's page *Emojis* | `karthu-fx-showcase/src/main/resources/org/karthu/fx/showcase/showcase/emojis-sample.md` |

## Replacing a drawing

1. Open the emoji's file in a drawing program or a text editor. Its name is the emoji's code, the
   next section says how to read it; `emojis.txt` names the file beside the emoji's name.
2. Change it in the style below and save it under the same name.
3. [Check it](#checking).

## Adding an emoji

1. **Find its code.** [Unicode's table of all emojis](https://unicode.org/emoji/charts/full-emoji-list.html)
   has it in the column *Code*, such as `U+1F680` for 🚀.
2. **Name the file after it**: without `U+`, in small letters, several codes joined by a hyphen.
   `U+1F680` becomes `1f680.svg`, and `U+2764 U+FE0F` becomes `2764-fe0f.svg`.
3. **Draw it** in the style below and put the file beside the others.
4. **Add its line to `emojis.txt`**, at the place where it belongs among the others, which is its
   place in the chat's emoji picker too:

   ```
   1f680.svg       rocket
   2764-fe0f.svg   heart                     <3
   1f44d.svg       +1 thumbsup
   ```

   The file, its names and, if it has any, its typed smileys. **Two or more spaces** separate these
   three columns, **one space** two names or two smileys. Take the names GitHub uses, without the
   colons: a search for the code, such as `1f680`, in [GitHub's list](https://api.github.com/emojis)
   finds them. The first name is what a screen reader says. A name and a smiley belong to one emoji
   only.
5. **Add its row** to a table in `emojis-sample.md`, for the showcase, and the same row to this page.
   Names and smileys stand between backticks, and a `|` in a smiley is written `\|`.
6. [Check it](#checking).

## The style

- The drawing area is a square of 32 by 32. Leave about 2 free on each side.
- An emoji is about 17 pixels high in a text. Use few, large shapes and look at the drawing at that
  size, on a dark and on a light background: the colours are the same on both.
- Flat colours, no outline around the whole and no shading. Lines are about 2 wide with round ends.
- A face is a yellow disc with its centre at 16, 16 and a radius of 14, its eyes and mouth dark brown.
- Draw it yourself. A drawing traced or copied from another emoji set or a font brings that set's
  licence along.

| Colour | For |
|---|---|
| `#FFCB3D` | faces and hands |
| `#5A3A1C` | eyes, mouths and brows |
| `#FFFFFF` | teeth, the tick, a window |
| `#E5484D` | red: hearts, the cross, anger |
| `#4AA8F0` | blue: tears, sleeves |
| `#3FB265` | green |
| `#FFC21F` | yellow of signs and things |
| `#F4622A` | flames |
| `#22252E` | black: glasses |
| `#8A93A6` | grey: metal |

A drawing that needs one more colour, such as blushing cheeks, may have it.

## What a file may hold

The library reads the simple part of SVG and refuses the rest, so that no drawing ever shows wrong:

- **It reads** a square `viewBox`, groups, paths, circles, ellipses, rectangles and polygons, each
  filled or stroked with a plain colour.
- **It refuses** gradients and patterns, transparency, texts, pictures, dashed lines, clipping,
  masks, filters and transforms, and the elements `line`, `polyline` and `use`.

In a drawing program such as Inkscape:

- Set the page to 32 by 32 pixels before you draw, and the scale to 1, so that the `viewBox` is
  `0 0 32 32`.
- Use plain colours at an opacity of 100 % only, for the shape as well as for its fill and its line.
- Turn texts, straight lines and clones into paths (*Path > Object to Path*).
- Moving or turning a group, and at times a shape, leaves a `transform` in the file. Ungroup
  everything (*Object > Ungroup*). Turn a shape that keeps one into a path and move it one step to
  the right and back with the arrow keys, which writes its place into the path itself.
- Save as *Plain SVG* or *Optimized SVG*. What the program notes for itself in the file is skipped.

## Checking

In the folder of the project, with JDK 25 and Maven:

```bash
mvn clean test -pl karthu-fx-showcase -am "-Dtest=EmojiSetTest,EmojisShowcaseTest" "-Dsurefire.failIfNoSpecifiedTests=false"
```

It ends with `BUILD SUCCESS`, or it names each mistake with its file or line:

| The message | What to do |
|---|---|
| `emojis.txt names 1f680.svg, but no such file lies beside the list` | add the file, or correct its name in the list |
| `1f680.svg has no line in emojis.txt` | add its line |
| `emojis.txt, line 35: the name rocket stands in line 34 already` | give the emoji another name |
| `1f680.svg, line 2, <path>: its fill "url(#g)" is a gradient or a pattern` | paint that shape in one colour; the line is the one in the SVG file |
| `1f680.svg has no row` | add its row to `emojis-sample.md` |
| `rows of emojis-sample.md that docs/emojis.md lacks` | add the row to this page |

`EmojiSetTest` checks the drawings and the list, `EmojisShowcaseTest` the showcase's page and this
one. Then look at the emoji among the others, on the page *Emojis* of the
[showcase](getting-started.md#build-and-run-the-showcase), in both appearances.
