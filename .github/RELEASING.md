# Releases

1. Use [Conventional Commits](https://www.conventionalcommits.org/).
2. Release Please opens a release PR on `main` with version and changelog updates.
3. Merge the release PR once CI passes. The workflow builds and tests the JAR, then
   publishes it automatically.

If packaging fails, the release stays a draft. Fix the failure and rerun the failed jobs.

Repository setup: add a fine-grained PAT as the `RELEASE_PLEASE_TOKEN` secret with
contents, issues, and pull request write access for this repository.
