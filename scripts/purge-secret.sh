#!/usr/bin/env bash
# Purge a leaked secret from every commit of a public repo and force-push the rewrite.
# Rotate the secret first; this only hides it from future history.
set -euo pipefail

DRY_RUN=0
YES=0
case "${1:-}" in
  --dry-run) DRY_RUN=1 ;;
  --yes | -y) YES=1 ;;
  "") ;;
  *) echo "usage: $0 [--dry-run] [--yes]   (prompts for the secret; PURGE_SECRET= also works but lands in shell history)"; exit 2 ;;
esac

command -v git-filter-repo >/dev/null || { echo "git-filter-repo not installed"; exit 1; }
cd "$(git rev-parse --show-toplevel)"
REMOTE=$(git remote get-url origin)
BRANCH=$(git symbolic-ref --short HEAD || echo HEAD)

if [ -z "${PURGE_SECRET:-}" ]; then
  read -rsp "secret to purge (not echoed, not in shell history): " PURGE_SECRET
  echo
fi
[ -n "${PURGE_SECRET:-}" ] || { echo "no secret given"; exit 1; }

# the rewrite is followed by a hard reset, so unsaved work would be lost
[ -z "$(git status --porcelain)" ] || { echo "working tree is dirty; commit or stash first"; exit 1; }

TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT

echo "==> mirror-cloning $REMOTE"
git clone --quiet --mirror "$REMOTE" "$TMP/mirror"

if [ -z "$(git -C "$TMP/mirror" log --all --oneline -S"$PURGE_SECRET" | head -1)" ]; then
  echo "secret not found in history, nothing to do"
  exit 0
fi
echo "==> found in: $(git -C "$TMP/mirror" log --all --format='%h %s' -S"$PURGE_SECRET" | tr '\n' ';')"

printf '%s==>REDACTED\n' "$PURGE_SECRET" >"$TMP/replace.txt"
git -C "$TMP/mirror" filter-repo --force --replace-text "$TMP/replace.txt" >/dev/null
git -C "$TMP/mirror" remote add origin "$REMOTE" # filter-repo drops the remote

if [ -n "$(git -C "$TMP/mirror" log --all --oneline -S"$PURGE_SECRET" | head -1)" ]; then
  echo "rewrite failed, secret still present; aborting before push"
  exit 1
fi
echo "==> rewritten: $(git -C "$TMP/mirror" log --oneline -1)"

if [ "$DRY_RUN" = 1 ]; then
  echo "dry run: would now force-push all refs to $REMOTE"
  exit 0
fi

if [ "$YES" = 0 ]; then
  read -rp "force-push rewritten history to $REMOTE? type yes: " answer
  [ "$answer" = yes ] || { echo "aborted"; exit 1; }
fi

# --all/--tags instead of --mirror: GitHub rejects pushes touching refs/pull/*
echo "==> force-pushing all refs"
git -C "$TMP/mirror" push --force "$REMOTE" --all
git -C "$TMP/mirror" push --force "$REMOTE" --tags

echo "==> syncing local $BRANCH"
git fetch --quiet --prune origin
if git rev-parse --verify --quiet "origin/$BRANCH" >/dev/null; then
  git reset --hard --quiet "origin/$BRANCH"
else
  echo "WARN: origin/$BRANCH not found, leave local branch alone"
fi

git reflog expire --expire=now --all
git gc --prune=now --quiet

if [ -n "$(git log --all --oneline -S"$PURGE_SECRET" | head -1)" ]; then
  echo "WARN: secret still reachable locally, check git worktree list"
else
  echo "OK: $REMOTE history is clean"
fi

cat <<EOF

Still to do by hand:
  1. rotate the secret in the provider dashboard (assume it was scraped)
  2. leftover worktrees hold the old commits: git worktree list, then remove + re-add them
  3. on-disk copies grep still finds: apps/.env, .scratch/*, .codegraph/codegraph.db
  4. GitHub keeps old blobs reachable by SHA until you ask:
     https://support.github.com -> "Remove sensitive data / cached views"
EOF