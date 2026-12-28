#!/usr/bin/env bash
# Keeps the newest $KEEP_RELEASES test builds (GitHub releases) and workflow runs, plus any
# tag listed in $KEEP_TAGS (builds that went to Google Play). Deletes the rest.
set -u
KEEP_RELEASES=${KEEP_RELEASES:-5}
KEEP_TAGS=" ${KEEP_TAGS:-} "

echo "== releases =="
gh release list --limit 500 --json tagName,createdAt --jq 'sort_by(.createdAt) | reverse | .[].tagName' > /tmp/tags.txt
n=0
while read -r tag; do
  [ -z "$tag" ] && continue
  n=$((n+1))
  if [ $n -le "$KEEP_RELEASES" ] || [[ "$KEEP_TAGS" == *" $tag "* ]]; then echo "keep $tag"; continue; fi
  echo "delete $tag"; gh release delete "$tag" --yes --cleanup-tag || true
done < /tmp/tags.txt

echo "== workflow runs =="
gh api --paginate "repos/$GH_REPO/actions/runs?per_page=100" --jq '.workflow_runs[] | "\(.id) \(.status)"' > /tmp/runs.txt
n=0
while read -r id status; do
  [ -z "$id" ] && continue
  n=$((n+1))
  if [ $n -le "$KEEP_RELEASES" ] || [ "$status" != "completed" ]; then continue; fi
  gh api -X DELETE "repos/$GH_REPO/actions/runs/$id" >/dev/null 2>&1 && echo "deleted run $id"
done < /tmp/runs.txt
true
