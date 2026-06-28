# Demo: Infrastructure as Code, three ways

The same DigitalOcean droplet provisioned with three tools, so you can compare the workflows side by side:

- `pulumi/` Pulumi with Java
- `opentofu/` OpenTofu (Terraform-compatible HCL)
- `ansible/` Ansible (provisions nginx + haproxy via roles)

> Heads up: every path here creates real DigitalOcean resources and can incur cost. Destroy them when done.

## Prerequisites

- A DigitalOcean account and a personal access token
- An SSH key uploaded to DigitalOcean named `iac-for-everyone` (the OpenTofu and Ansible configs reference it)
- Tool-specific CLIs (see each section)

Set your token (used by all three):

```bash
export DIGITALOCEAN_ACCESS_TOKEN=dop_v1_xxxxxxxxxxxxxxxxxxxx
```

Generate the SSH key if you do not have one, then upload its public key to DigitalOcean as `iac-for-everyone`:

```bash
ssh-keygen -t rsa -f iac-for-everyone -C "you@example.com"
```

## Pulumi (Java)

Requires the Pulumi CLI, Java 17+, and Maven. Needs a Pulumi account and token.

```bash
cd pulumi/pulumi-iac
pulumi stack ls
pulumi up         # provision
pulumi destroy    # tear down
```

## OpenTofu

Requires the OpenTofu CLI (`tofu`).

```bash
cd opentofu
tofu init
tofu plan
tofu apply        # provision
tofu destroy      # tear down
```

## Ansible

Requires Ansible. Put target host IPs in `ansible/hosts.yml`, then run the playbooks.

```bash
cd ansible
ansible-playbook nginx.playbook.yaml
ansible-playbook happroxy.playbook.yaml
```

## Notes

- Generated state and keys are gitignored: `.terraform/`, `*.tfstate*`, `pulumi/**/target/`, and `sshkeys/`.
- See `PROJECT.md` for the original talk notes (Spanish) and `pulumi/README.md`, `opentofu/README.md`, `ansible/README.md` for per-tool detail.
