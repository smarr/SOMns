#!/bin/bash -eux

apt-get update
apt-get install -y build-essential ca-certificates curl git libgtk-3-0t64 libxtst6 \
  python3 python3-venv xz-utils zlib1g-dev

node_archive=node-v24.23.0-linux-x64.tar.xz
node_download_dir="$(mktemp -d)"
trap 'rm -rf "$node_download_dir"' EXIT
curl -fsSL "https://nodejs.org/dist/v24.23.0/$node_archive" -o "$node_download_dir/$node_archive"
(
  cd "$node_download_dir"
  printf '%s  %s\n' 2fc22187ff0f84142061112bb34fa8e1f5161172f0735b8aa98ba45917fa2369 "$node_archive" | sha256sum --check
  tar -xJf "$node_archive" -C /usr/local --strip-components=1
)

python3 -m venv /opt/rebench
/opt/rebench/bin/pip install git+https://github.com/smarr/ReBench
ln -sf /opt/rebench/bin/rebench /usr/local/bin/rebench

# enable nice without sudo
echo "artifact       -     nice       -20" >> /etc/security/limits.conf
