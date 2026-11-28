#!/usr/bin/env bash
# Prepara una instancia EC2 (Ubuntu Server 24.04 LTS) NUEVA para Ruta Viva.
# Sigue el apartado "Configuracion de EC2" del Notion de la materia:
#   Git -> Docker (repo oficial) -> Jenkins LTS con JDK 21
# y agrega lo que vimos en clase: swap y /tmp de 2 GB.
# Uso (dentro de la EC2):  bash scripts/setup-ec2.sh
set -euo pipefail

paso() { echo; echo "==== $1"; }

# ---------------------------------------------------------------- Git
paso "1/6 Instalacion de Git"
sudo apt update
sudo apt install -y git
git --version

# ---------------------------------------------------------------- Docker
paso "2/6 Instalacion de Docker (repositorio oficial)"
if ! command -v docker > /dev/null; then
    sudo apt update
    sudo apt install -y ca-certificates curl gnupg lsb-release

    sudo install -m 0755 -d /etc/apt/keyrings
    sudo curl -fsSL https://download.docker.com/linux/ubuntu/gpg \
        -o /etc/apt/keyrings/docker.asc
    sudo chmod a+r /etc/apt/keyrings/docker.asc

    echo \
      "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu \
      $(. /etc/os-release && echo "${UBUNTU_CODENAME:-$VERSION_CODENAME}") stable" | \
      sudo tee /etc/apt/sources.list.d/docker.list > /dev/null

    sudo apt update
    sudo apt install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
else
    echo "Docker ya esta instalado, se omite"
fi
# Docker sin sudo (hay que salir y volver a entrar por ssh)
sudo usermod -aG docker "$USER"
sudo systemctl enable --now docker

# ---------------------------------------------------------------- Jenkins
paso "3/6 JDK 21 para Jenkins"
sudo apt update
sudo apt install -y fontconfig openjdk-21-jre
java -version

paso "4/6 Instalacion de Jenkins LTS"
if [ ! -f /usr/share/java/jenkins.war ]; then
    sudo wget -O /etc/apt/keyrings/jenkins-keyring.asc \
        https://pkg.jenkins.io/debian-stable/jenkins.io-2026.key
    echo "deb [signed-by=/etc/apt/keyrings/jenkins-keyring.asc]" \
        https://pkg.jenkins.io/debian-stable binary/ | sudo tee \
        /etc/apt/sources.list.d/jenkins.list > /dev/null
    sudo apt update
    sudo apt install -y jenkins
else
    echo "Jenkins ya esta instalado, se omite"
fi
# El pipeline corre "docker compose", asi que Jenkins debe estar en el grupo docker
sudo usermod -aG docker jenkins
sudo systemctl enable jenkins
sudo systemctl restart jenkins

# ---------------------------------------------------------------- Memoria
paso "5/6 Swap de 2 GB y /tmp de 2 GB"
if ! swapon --show | grep -q /swapfile; then
    sudo fallocate -l 2G /swapfile
    sudo chmod 600 /swapfile
    sudo mkswap /swapfile
    sudo swapon /swapfile
    echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab > /dev/null
else
    echo "El swap ya existe, se omite"
fi
if findmnt -n -o FSTYPE /tmp | grep -q tmpfs; then
    sudo mkdir -p /etc/systemd/system/tmp.mount.d
    printf '[Mount]\nOptions=mode=1777,strictatime,nosuid,nodev,size=2G\n' \
        | sudo tee /etc/systemd/system/tmp.mount.d/size.conf > /dev/null
    sudo systemctl daemon-reload
    sudo mount -o remount,size=2G /tmp
else
    echo "/tmp no es tmpfs, no hace falta"
fi

# ---------------------------------------------------------------- Verificacion
paso "6/6 Verificando"
git --version
docker --version
docker compose version
java -version 2>&1 | head -1
sudo systemctl status jenkins --no-pager | head -3
echo "Puerto de Jenkins:"
sleep 10
sudo lsof -i -P -n | grep java || echo "(Jenkins sigue arrancando, vuelve a revisar en 30 s)"

echo
echo "================================================================"
echo " Contrasena inicial de Jenkins (copiala):"
sudo cat /var/lib/jenkins/secrets/initialAdminPassword 2>/dev/null \
    || echo " (todavia no existe: espera 30 s y corre sudo cat /var/lib/jenkins/secrets/initialAdminPassword)"
echo
echo " IMPORTANTE: sal con 'exit' y vuelve a entrar por ssh para usar"
echo " docker sin sudo. Prueba con: docker run hello-world"
echo "================================================================"
