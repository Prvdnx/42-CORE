#!/bin/bash
# ft_hangouts project runner — project-specific defaults live HERE in the project.
# Delegates generic work (emulator, env, gradle) to goinfre Studio scripts.
# Usage: ./run.sh [--headless] [--clean] [--fresh] [--purge] [gradle-task]
#   default: GUI emulator, installDebug
#   --clean: gradle clean first (fresh build, keeps app data)
#   --fresh: clean + wipe app data/permissions after install (fresh DB/prefs)
#   --purge: delete ALL generated/machine-local files for submission, then exit
set -e

# Remove every generated or machine-specific file so the folder is submission-ready.
# (Not `git clean` — this must work even outside a repo.)
purge() {
  rm -rf "$PROJECT_DIR/app/build" "$PROJECT_DIR/build" \
         "$PROJECT_DIR/.gradle" "$PROJECT_DIR/.kotlin" \
         "$PROJECT_DIR/.idea" "$PROJECT_DIR/captures"
  rm -f "$PROJECT_DIR/local.properties" "$PROJECT_DIR/.DS_Store"
  echo "Purged build outputs, caches and machine-local files."
}
PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
AVD="${AVD:-ft_hangouts}"
STUDIO_SCRIPTS="$HOME/sgoinfre/$USER/android/scripts"
EMU_FLAG=""
CLEAN=0
FRESH=0
while [ $# -gt 0 ]; do
  case "$1" in
    --headless) EMU_FLAG="--headless"; shift ;;
    --clean)    CLEAN=1; shift ;;
    --fresh)    CLEAN=1; FRESH=1; shift ;;
    --purge)    purge; exit 0 ;;
    *)          break ;;
  esac
done
TASK="${1:-installDebug}"

# adb/gradle need the SDK on PATH even when run from a plain shell
ENV_SH="$STUDIO_SCRIPTS/../env.sh"
if [ -f "$ENV_SH" ]; then source "$ENV_SH"; fi

if [ "$CLEAN" = 1 ]; then
  (cd "$PROJECT_DIR" && ./gradlew clean --console=plain)
fi

# No exec: a --fresh run needs a post-install step.
"$STUDIO_SCRIPTS/run-app.sh" "$PROJECT_DIR" "$AVD" "$TASK" "$EMU_FLAG"

if [ "$FRESH" = 1 ]; then
  case "$TASK" in
    install*)
      # installDebug keeps data; this is the actual reset (DB, prefs, perms)
      adb shell pm clear com.example.ft_hangouts >/dev/null 2>&1 || true
      ;;
  esac
fi
