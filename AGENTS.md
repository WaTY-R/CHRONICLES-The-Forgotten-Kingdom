# CHRONICLES · Mutual authorship

Permanent agreement for every new commit by either owner, regardless of task, size, contribution split or client. Applies to feature/*, fix/*, test and dev. Never change main without owner approval. Use feature or fix → test → dev. Keep #83 out of dev until game acceptance.

On every new clone and before Codex work check git config --get core.hooksPath. If unset run git config --local core.hooksPath .githooks. Preserve existing custom hooks by chaining them. Verify git var GIT_AUTHOR_IDENT matches the actual owner when working on their behalf. Never silently change identity or attribute outside contributors. Use the confirmed addresses below. Keep this policy and hooks when branching from dev. Sync older branches before work.

For Davit (davitayvazyan2807) end the message with a blank line and this trailer exactly once:

    Co-authored-by: Suren Ayvazyan <suren13.128@gmail.com>

For Suren Ayvazyan (count-rzy) use:

    Co-authored-by: Davit <davit091882701@gmail.com>

Keep other authors' trailers before the required line. Never rewrite existing history. Inspect git log -1 --format=%B before publishing. For GitHub API, web, automated merge or squash, explicitly supply the final trailer for the resulting author because local hooks do not run. Include Davit and Suren Ayvazyan in each affected PR description. Preserve original commits on normal merge. Verify the resulting message, GitHub attribution and Mutual credit check after merging. Never bypass failed checks. No automatic edits of third-party commits.

Manual range check in Git Bash with full history:

    sh .githooks/credit check origin/dev HEAD

A failed push workflow reports a violation after publication. Require the credit job in branch protection to gate merges.
