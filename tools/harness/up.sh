#!/bin/sh
# usage: [IMG=mc-test:j17] [CAPS="--cpus 8 --memory 6g"] [GPU=none] up.sh <name> <seed>
# Fresh container, shared login volume (hmc-data), private throwaway game dir.
# GPU: default = WSL2 D3D12 passthrough (Windows + NVIDIA). GPU=none = software rendering (any host, slow).
export MSYS_NO_PATHCONV=1
H=$(dirname "$0")
if [ "${GPU-wsl}" = none ]; then
  GPUARGS="-e LIBGL_ALWAYS_SOFTWARE=1"
else
  GPUARGS="--gpus all --device /dev/dxg -v /usr/lib/wsl:/usr/lib/wsl:ro -e LD_LIBRARY_PATH=/usr/lib/wsl/lib -e GALLIUM_DRIVER=d3d12 -e MESA_D3D12_DEFAULT_ADAPTER_NAME=NVIDIA"
fi
docker run -d --name "$1" ${CAPS---cpus 6 --memory 4g} $GPUARGS -v hmc-data:/root -v /root/game ${IMG-mc-test} >/dev/null
docker cp "$H/s/base/." "$1:/root/game/"
docker cp "$H/s/$2/." "$1:/root/game/"
docker cp "$H/run.py" "$1:/tmp/run.py"
docker cp "$H/server.py" "$1:/tmp/server.py"
