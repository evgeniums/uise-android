#!/bin/sh
#
# Copyright 2026 Evgeny Sidorov (decfile.com)
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
#     http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.
#
# Regenerates the reference rectangles of the album layout tests from a uise-desktop source tree.
# Usage: generate.sh <uise-desktop directory> [output file]
# Needs clang++ and Qt 6 (found through qmake, or set QT_LIBS to its library directory).

set -eu

if [ $# -lt 1 ]; then
    echo "usage: $0 <uise-desktop directory> [output file]" >&2
    exit 2
fi

here=$(cd "$(dirname "$0")" && pwd)
desktop=$1
output=${2:-$here/../../uise/src/test/resources/album-desktop-reference.txt}
qt_libs=${QT_LIBS:-$(qmake -query QT_INSTALL_LIBS)}

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

# -ffp-contract=off: no fused multiply-add, so that the arithmetic is the IEEE arithmetic of the JVM.
if [ "$(uname)" = Darwin ]; then
    qt_flags="-F $qt_libs -I $qt_libs/QtCore.framework/Headers -framework QtCore -Wl,-rpath,$qt_libs"
else
    qt_include=${QT_INCLUDE:-$(qmake -query QT_INSTALL_HEADERS)}
    qt_flags="-fPIC -I $qt_include -I $qt_include/QtCore -L $qt_libs -lQt6Core -Wl,-rpath,$qt_libs"
fi

# shellcheck disable=SC2086
"${CXX:-clang++}" -std=c++17 -O2 ${FP_FLAGS:--ffp-contract=off} \
    -I "$desktop/include" $qt_flags \
    "$here/dump.cpp" "$desktop/src/albumlayout.cpp" "$desktop/src/albumlayoutpresets.cpp" \
    -o "$work/dump"

mkdir -p "$(dirname "$output")"
"$work/dump" > "$output"
echo "$(($(wc -l < "$output") - 1)) albums written to $output"
