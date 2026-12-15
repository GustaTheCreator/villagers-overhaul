FROM ubuntu:24.04
ARG JAVA=21
RUN apt-get update && DEBIAN_FRONTEND=noninteractive apt-get install -y --no-install-recommends \
    ca-certificates openjdk-${JAVA}-jre xvfb xauth x11-xserver-utils libgl1 libgl1-mesa-dri libglx-mesa0 mesa-utils \
    libxrandr2 libxcursor1 libxi6 libxinerama1 libxxf86vm1 libopenal1 imagemagick xdotool python3 procps pciutils \
 && rm -rf /var/lib/apt/lists/*
ADD --checksum=sha256:1f262b3e2f35569e437635bb958ab766da70e4619530b46f23cbc69dea85c318 --chmod=755 https://github.com/headlesshq/headlessmc/releases/download/3.0.0-RC9/headlessmc-launcher-linux-x64 /usr/local/bin/headlessmc
ENV HOME=/root DISPLAY=:99
WORKDIR /root
CMD ["Xvfb", ":99", "-screen", "0", "1600x900x24", "+extension", "GLX", "+render", "-noreset"]
