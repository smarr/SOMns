#!/bin/bash
set -e # make script fail on first error

SCRIPT_PATH="$(cd "$(dirname "$0")" && pwd)"
source "$SCRIPT_PATH/config.inc"

if ! command -v packer >/dev/null; then
  printf 'Install Packer before building the SOMns VirtualBox image.\n' >&2
  exit 1
fi

if [ ! -r "$ARTIFACT_BASE_OVA" ]; then
  printf 'Set ARTIFACT_BASE_OVA to a readable Ubuntu 24.04 x86-64 base image. Tried %s\n' "$ARTIFACT_BASE_OVA" >&2
  exit 1
fi

echo Compose a VirtualBox Image
pushd "$SCRIPT_PATH"

packer build -force packer.json

echo File Size
ls -sh ~/artifacts/${BOX_NAME}/*

echo MD5
md5sum ~/artifacts/${BOX_NAME}/*

chmod a+r ~/artifacts/${BOX_NAME}/*
