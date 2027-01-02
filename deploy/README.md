# VPS deployment setup

Target: Hetzner Cloud CX23, Ubuntu 24.04, x86_64, domain `smort.felixkroemer.com`.

1. **DNS:** create an A record `smort.felixkroemer.com` pointing to the server IPv4.
2. **Firewall:** attach a Hetzner Cloud Firewall to the server with inbound TCP 22, 80, 443 and UDP 443; outbound allow all. Use the Hetzner firewall rather than relying on UFW, since Docker bypasses UFW.
3. **Server setup** (SSH as `root`):

   ```bash
   apt-get update
   apt-get install -y docker.io docker-compose-v2

   adduser --disabled-password --gecos "" fekr
   usermod -aG docker fekr
   mkdir -p /home/fekr/.ssh
   cp /root/.ssh/authorized_keys /home/fekr/.ssh/
   chown -R fekr:fekr /home/fekr/.ssh
   chmod 700 /home/fekr/.ssh
   chmod 600 /home/fekr/.ssh/authorized_keys

   mkdir -p /opt/smort
   chown fekr:fekr /opt/smort
   ```

4. **Environment:** copy the untracked `.env` to `/opt/smort/.env` (see `.env.example` for keys; `BASE_DATA_DIR=/data`):

   ```bash
   scp .env fekr@smort.felixkroemer.com:/opt/smort/.env
   ssh fekr@smort.felixkroemer.com chmod 600 /opt/smort/.env
   ```

5. **Deploy** from this repo:

   ```bash
   ./scripts/deploy-vps.sh
   ```

   Defaults are host `smort.felixkroemer.com`, user `fekr`, remote dir `/opt/smort`; override with `VPS_HOST`, `VPS_USER`, `REMOTE_DIR`.

6. **Verify:**

   ```bash
   curl -fsS https://smort.felixkroemer.com/actuator/health
   ```

No backups are configured.
