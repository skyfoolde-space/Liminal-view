# Codex Cloud handoff — start and resume from anywhere

**This is a prepared repository package, not a deployed project.** It does not create a remote repository, publish an app, install an SDK, or connect your personal devices. The source tree is ready to import; all implemented work so far is documentation and calibration preparation.

## Recommended route: private Git-backed project

1. Extract the handoff ZIP. The `found-footage/` folder is the actual repository working tree. Put its contents at the **root** of your private Git repository. `AGENTS.md` must appear at that root, not inside an unexpected extra folder. Do not upload only the ZIP as a committed binary. A separate optional Git bundle preserves local history.
2. Use a new private GitHub or GitLab repository you control, or an existing intended Found Footage repository. If it already contains work, do not overwrite it; import on a branch or reconcile with its history. Do not commit private reference footage, credentials, APKs, keys or SDK caches.
3. In Codex Cloud (mobile Codex or web/desktop Cloud workspace), select or create an environment associated with the repository available through your connected account. Make sure the checked-out branch actually contains these files. A reusable environment is preferable for repeatable dependencies. Verify by asking Codex to list root files and read AGENTS. Select GPT-6.3 Astra if offered in the actual model picker.
4. Paste the text **below the horizontal rule** in `MASTER-DEVELOPMENT-PROMPT.md` into your first Cloud task. This tells the model to load the decisions instead of assuming conversation memory. Keep the repository as the authority, not an indefinitely long prompt.
5. Let Codex perform Task 1's real environment preflight and foundation work. Review the changed files, test evidence, blockers and commits. Do not allow a success claim if Android tooling or physical test requirements were unavailable. Make a commit or PR in the connected private repo when you are ready to preserve verified changes for the next task. A cloud task workspace alone is not the durable cross-task handoff.
6. Use the next-task status recorded in `docs/development-progress.md` after importing a new branch or starting a new session. Do not paste old bootstrap instructions that cause it to reinitialize the repository.

Official Codex Cloud documentation confirms that Cloud can start with a default environment or connect available GitHub/GitLab repositories, and that tasks may run separately from the user's computer. The documented interface can change; use the visible controls in your account. See sources below.

### If you cannot upload extracted files from mobile

If your Cloud interface supports file attachments and offers a default environment without a repository, attach the ZIP and ask Codex to extract and inspect it in a fresh directory before applying the master prompt. Attachment availability and ability to persist the extracted tree depend on the interface; verify the actual files are present. Do not assume the agent has access to this chat's Library unless it can read the attachment.

If a connected private repository is necessary but you cannot upload files directly from your device, first ask Codex to help import the attachment into an authorized workspace and commit to the intended repository. If no attachment or import path is available, save the ZIP and use a device that can extract/upload it later. Avoid copying tens of thousands of words into each Codex message.

## Optional Git history import

If using a shell on a computer or authorized Cloud workspace with the archive available, the top-level `found-footage-history.bundle` contains the prior original Git history plus handoff commit. Clone it locally rather than creating a separate history from the extracted snapshot:

```sh
git clone -b development/foundation found-footage-history.bundle found-footage-repo
cd found-footage-repo
git log --oneline -5
git status --short --branch
```

To preserve that history in a new empty private remote, only after confirming its address and permissions, add the intended remote and push the development branch. Do not push to an unintended public repository. You may also use the extracted working tree without importing the history; the progress log records previous commit identifiers as provenance even if a new remote begins with a snapshot commit.

## Cloud environment requirements

Task 1, not this handoff, installs or verifies the Android toolchain. In the actual reusable Cloud environment, verify:

- JDK 17 proposed baseline; Gradle wrapper, SDK and build tools per approved plan; Android SDK and stable compatible Kotlin/Compose/Camerax/Room/Media3 pins.
- Official dependency sources, authorized limited build-network access, reproducible checksums and pinned versions. Do not grant arbitrary network access or commit credentials. Core app runtime remains offline.
- Emulator or connected instrumentation availability. The physical Pixel 10 and second real Android phone remain essential for real camera, encoder, thermal and performance qualification. No availability assumed while owner is away.
- Build/lint/host unit tests and actual instrumentation results. Report partial status rather than bypassing gates.

The current source archive intentionally contains no speculative setup script: previous sandbox lacked SDK, Gradle and JDK17 and did not establish a valid download/build. Codex should inspect its actual Cloud container and author the reproducible setup during Task 1, verifying official toolchain versions. Never install random third-party package scripts to make a status green.

## What to check after master prompt

A correctly oriented agent should independently state:
- Camera-first hybrid, clean retained source by default and shared source-based rendering.
- Eight camera profiles, sixteen scene recipes, six atmospheres and four media conditions.
- Authentic recording behavior and physical calibration over gimmicky glitches.
- No decorative slashes, real thumbnail assets, final UI design approval still required.
- Task 1 open, Task 2 physically gated, Task 13 partially documented, no runnable app or verified calibration yet.

If the agent proposes an unrelated web application, a synthetic horror generator, a screenshot-only novelty filter app, an unapproved polished UI, completed calibration, or a massive rewrite of the plan: stop and point it back to AGENTS and the approved spec. The new model is not entitled to invent approvals just because it did not participate in the conversation.

## Sources for current Codex behavior

- Codex Cloud overview and quickstart: https://developers.openai.com/codex/cloud (also https://learn.chatgpt.com/docs/cloud)
- Custom project instructions and discovery: https://developers.openai.com/codex/guides/agents-md (also https://learn.chatgpt.com/docs/agent-configuration/agents-md)
- Official Cloud legacy environment guide (only if your integration uses that legacy surface): https://developers.openai.com/codex/cloud/environments

A new agent gains the captured decisions and documented evidence, but it does not literally inherit every experience or tacit assumption from this chat. This package addresses that limitation through explicit creative guardrails, a standing instructions file, a decision ledger, tests, real visual gates and bounded work. Keep those files maintained as the application evolves.
