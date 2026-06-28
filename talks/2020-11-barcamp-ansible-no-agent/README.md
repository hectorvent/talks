# Ansible: IT Automation Without an Agent

**Event + Date:** BarCamp Dominican Republic, November 2020

## Abstract

An introduction to Ansible, the agentless open-source IT automation tool. It shows how to configure systems, deploy software, and orchestrate workflows using simple YAML playbooks, with no agent installed on the target nodes. The demo builds a web cluster (Nginx behind HAProxy) three ways, from ad-hoc commands to roles.

## Slides

[Google Slides](https://docs.google.com/presentation/d/18_DYIh5jJI_1FvUvS_oaOnfDmLPneRRBTGjbdMrvSoY/edit)

## Recording

Not yet available.

## Demo

[./demo](demo) three progressive web-cluster demos (`webcluster-01`, `02`, `03`).

## Stack

- Ansible 2.10.3 (controller only)
- YAML playbooks
- OpenSSH
- Nginx + HAProxy
- Debian 10 targets
