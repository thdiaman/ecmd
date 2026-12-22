#!/bin/sh
# Compiles the renderer classes of the plug-in (no Eclipse needed) and runs RendererSmokeTest on them.
# Optional: sh run-renderer-test.sh out ../samples/ecmd-demo/STATUS.md  also writes out/STATUS-light.html / -dark.html
# Needs a JDK 17+ on the PATH.
here=$(cd "$(dirname "$0")" && pwd)
plugin="$here/../com.ecmd.plugin"
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
src="$plugin/src/com/ecmd/plugin/preview"
javac --release 17 -encoding UTF-8 -cp "$plugin/lib/*" -d "$out" \
  "$src/UrlResolver.java" "$src/HtmlFilter.java" "$src/PreviewColors.java" "$src/PreviewCss.java" "$src/MarkdownRenderer.java" || exit 1
java -cp "$out:$plugin/lib/*" "$here/RendererSmokeTest.java" "$@"
