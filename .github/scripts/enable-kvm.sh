#!/usr/bin/env bash
# Grants the runner user access to /dev/kvm when the host exposes it.
#
# GitHub-hosted ARM runners (ubuntu-24.04-arm) run in VMs without nested
# virtualization, so /dev/kvm does not exist there and `udevadm trigger` fails
# with "Failed to open the device 'kvm': Invalid argument". That must not fail
# the job: the emulator falls back to software emulation in that case.
set -uo pipefail

echo 'KERNEL=="kvm", GROUP="kvm", MODE="0666", OPTIONS+="static_node=kvm"' \
    | sudo tee /etc/udev/rules.d/99-kvm4all.rules > /dev/null
sudo udevadm control --reload-rules || true
# Fails when the kvm device is absent (hosted ARM runners), which is expected.
sudo udevadm trigger --name-match=kvm || true

if [ ! -e /dev/kvm ]; then
    echo "::warning::/dev/kvm is not exposed by this runner; the emulator will run without hardware acceleration."
    exit 0
fi

ls -l /dev/kvm
if [ -r /dev/kvm ] && [ -w /dev/kvm ]; then
    echo "KVM is available."
else
    echo "::warning::/dev/kvm exists but is not accessible to ${USER:-the runner user}."
fi
