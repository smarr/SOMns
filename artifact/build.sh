#!/bin/bash -eux
cd "$HOME"
git clone "$GIT_REPO" "$REPO_NAME"
cd "$REPO_NAME"
git checkout "$COMMIT_SHA"

./som --setup mx
./som --setup labsjdk
export PATH="$HOME/mx:$PATH"
export JAVA_HOME="$PWD/libs/jvmci"

mx --env libgraal build
(cd tools/kompos && npm ci)

eclipse_sdk="$(mx --quiet paths --download ECLIPSE_SDK)"
ln -s "$eclipse_sdk/eclipse" "$HOME/eclipse"
mx eclipseinit

{
  printf '\nexport JAVA_HOME=%q\n' "$JAVA_HOME"
  printf 'export PATH=%q:"$PATH"\n' "$HOME/mx"
} >> "$HOME/.profile"

rebench -B --disable-data-reporting --no-denoise --faulty --setup-only "$REBENCH_CONF" SOMns
