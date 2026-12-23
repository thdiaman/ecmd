# EcMD

Markdown editor and viewer plugin for the Eclipse IDE.

- Opens `*.md` and `*.markdown` in an editor with two tabs along its bottom edge: **Markdown Source** and **Preview**
- **Markdown Source** is a normal Eclipse text editor: line numbers, undo/redo, dirty marker, Save and Save As, Find,
  spell checking (if enabled in Eclipse) and soft wrapping. By default the text is plain with bold headings, like a normal
  Eclipse text editor; Preferences > EcMD > "Markdown source colouring" can switch on a colour scheme (headings, code,
  links, quotes, list markers, table pipes, fenced code) in a light or dark palette matching the editor background
- Fold headings and fenced code blocks in the editor gutter
- **Preview** shows the same document, **including unsaved changes**, as a clean GitHub-style page:
  CommonMark plus GFM **tables** (borders, shaded bold header, zebra rows, wrapping, alignment), task lists,
  strikethrough and bare-URL links
- Relative images and links resolve next to the file; a relative link to another file opens it in Eclipse;
  web links open in the system browser and never replace the preview
- The preview follows the editor colours (light or dark theme), or can be forced to light or dark
- Editing shortcuts: `Ctrl+B` bold, `Ctrl+I` italic, `Ctrl+Shift+C` inline code, `Ctrl+Shift+V` switch between the
  two tabs. All are changeable in Preferences > General > Keys (filter "EcMD")
- No perspective, no project nature: it is an editor and nothing else

## Install

From the update site, once it is published with GitHub Pages (see "Release a new version"): in Eclipse, **Help >
Install New Software… > Add…** and enter

```
https://thdiaman.github.io/ecmd/
```

or install the offline copy (`ecmd-updatesite-<version>.zip`, built into `com.ecmd.updatesite/dist/`) with
**Add… > Archive…**. The content is not signed, so Eclipse shows an "unsigned content" warning.

Requirements:

- Eclipse on Java 17 or newer (the bundle requires `JavaSE-17`; it was built and run on Eclipse 4.39 with Java 25)
- A browser for the SWT `Browser` widget, which draws the **Preview**: on Windows the Microsoft Edge **WebView2**
  runtime (present on current Windows 10/11), on Linux WebKitGTK, on macOS the built-in WebKit. If it is missing, the
  Preview tab explains that and offers to open the rendered page in the system browser. Only Windows was tried.

If another Markdown editor is installed, Eclipse picks the default one by file association: Preferences >
General > Editors > File Associations > `*.md` > select "EcMD Markdown Editor" > Default. Or right-click a file >
Open With > EcMD Markdown Editor.

## Repository layout

| Folder | Contents |
|---|---|
| `com.ecmd.plugin/` | The Eclipse plug-in (Java sources, `plugin.xml`, bundled commonmark-java jars in `lib/`). See its [README](com.ecmd.plugin/README.md) |
| `com.ecmd.feature/` | Feature that wraps the plug-in for installation |
| `com.ecmd.updatesite/` | The p2 update site (generated files), its small website, and `build/` with the build script |
| `samples/ecmd-demo/` | A ready-to-use project (`STATUS.md`, `docs/notes.md`, an image) for trying everything |
| `tests/` | A renderer test that runs without Eclipse (`run-renderer-test.bat` / `.sh`) |
| `TESTING.md` | Build and launch commands, and the QA checklist |
| `.github/workflows/pages.yml` | Publishes `com.ecmd.updatesite/` with GitHub Pages |

## Develop

1. Eclipse **with PDE** (e.g. the Eclipse SDK, or "Eclipse IDE for RCP and RAP Developers"). A plain "Eclipse IDE for
   Java Developers" has no PDE, so it cannot run the plug-in project.
2. File > Import > Existing Projects into Workspace > select this folder (`com.ecmd.plugin` and `com.ecmd.feature`
   are found; `samples/ecmd-demo` is an ordinary project).
3. Right-click `com.ecmd.plugin` > Run As > Eclipse Application.
4. In the runtime workbench import `samples/ecmd-demo` and open `STATUS.md`.

See [TESTING.md](TESTING.md) for command-line builds and the checklist.

## Release a new version

1. Change the version in `com.ecmd.plugin/META-INF/MANIFEST.MF` (`Bundle-Version`) and in
   `com.ecmd.feature/feature.xml` (both `x.y.z.qualifier`, identical).
2. Run the build script in `com.ecmd.updatesite/build/` (needs a JDK 17+ on the `PATH` and an Eclipse that
   includes the p2 tools, e.g. an Eclipse SDK):
   - Windows: `build-site.bat --eclipse-home "C:\Program Files\eclipsesdk"`
   - Linux/macOS: `sh build-site.sh --eclipse-home /path/to/eclipse`

   Instead of `--eclipse-home` you can set the `ECLIPSE_HOME` environment variable. Every build replaces the p2
   repository in `com.ecmd.updatesite/` and the zip in `dist/` (pass `--keep-old` to keep older versions).
3. Commit and push the changed plug-in, feature and `com.ecmd.updatesite/` files. In the GitHub repository settings
   set Pages > Source to "GitHub Actions" once; the workflow then publishes the site.
4. Attach the zip from `dist/` to a GitHub release.

## License

Apache License 2.0, see [LICENSE](LICENSE). EcMD bundles commonmark-java 0.30.0 with its tables, strikethrough,
task-list and autolink extensions (BSD 2-Clause) and autolink-java 0.12.0 (MIT) in `com.ecmd.plugin/lib/`; their
licence texts are next to the jars.
