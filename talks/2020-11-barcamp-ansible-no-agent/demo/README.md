# Demo: Ansible web cluster (agentless)

Build a web cluster (Nginx behind HAProxy) three progressive ways. All tests were originally run on Debian 10 with Ansible 2.10.3.

## Prerequisites

- Ansible on the controller only (no agent on targets):
  ```bash
  pip3 install ansible
  ```
- One or more SSH-reachable Linux target hosts (Debian/Ubuntu)
- Your SSH public key installed on the targets

## Set up your inventory

Each demo ships an example inventory. Copy it and fill in your host IPs:

```bash
cd webcluster-01
cp hosts.dist hosts.yml      # webcluster-03 uses hosts.yml.dist
```

Verify the hosts are reachable:

```bash
ansible webservers -i hosts.yml -m ping
```

## Run the demos

```bash
# Demo 01: HAProxy via a single playbook
cd webcluster-01 && ansible-playbook -i hosts.yml haproxy.playbook.yml

# Demo 02: Nginx + HAProxy with Jinja2 templates
cd ../webcluster-02 && ansible-playbook -i hosts.yml nginx.playbook.yml haproxy.playbook.yml

# Demo 03: same, refactored into reusable roles
cd ../webcluster-03 && ansible-playbook -i hosts.yml nginx.playbook.yml haproxy.playbook.yml
```

Each `webcluster-XX/README.md` has the specifics.

## Environment variables and credentials

None. Ansible connects over SSH using your existing keys and inventory.

## Notes

See `PROJECT.md` for the original demo notes (Spanish), including ad-hoc command examples.
