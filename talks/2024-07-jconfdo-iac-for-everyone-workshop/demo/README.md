# Demo: IaC para Todos (hands-on workshop)

Seven modules that go from clicking in a web console to fully declarative infrastructure, all on DigitalOcean. Work through them in order.

> Heads up: most modules create real DigitalOcean resources and can incur cost. Destroy them when you finish each module.

## Prerequisites

Pinned versions used for this workshop:

- A DigitalOcean account and a personal access token
- SDKMAN, then Java 21.0.3-tem and Maven 3.9.4
- Docker 26.x
- doctl (DigitalOcean CLI)
- OpenTofu, Pulumi, and Ansible CLIs

Set your token (used across modules):

```bash
export DIGITALOCEAN_ACCESS_TOKEN=dop_v1_xxxxxxxxxxxxxxxxxxxx
```

A prebuilt dev-environment image is available if you prefer not to install tools on the host:

```bash
docker image pull hectorvent/iac-for-everyone
./run-image.sh
```

## Modules

| Module | Topic |
|--------|-------|
| `mod_01_environment_setup` | Set up the dev environment (DigitalOcean account, SDKMAN, Java/Maven, Docker, Pulumi) |
| `mod_02_manual_cluster` | Create the machines by hand in the DigitalOcean web console |
| `mod_03_manual_cluster_cli` | Same setup using the DigitalOcean CLI (doctl) |
| `mod_04_opentofu_tf` | Same setup with OpenTofu |
| `mod_05_pulumi_java` | Pulumi with Java |
| `mod_06_ansible` | Intro to Ansible |
| `mod_07_final_project` | Final project: web cluster with Nginx and HAProxy |

Each module folder has its own `README.md` with the exact commands.

## Notes

- See `PROJECT.md` for the original workshop overview (Spanish).
- Generated state and keys are gitignored: `.terraform/`, `*.tfstate*`, `target/`, and SSH keys.
