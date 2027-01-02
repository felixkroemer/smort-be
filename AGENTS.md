# AGENTS.md

## Git workflow
- Before starting any plan or task, set up an isolated git worktree under
  .worktrees/ (see the using-git-worktrees skill) and do all work there. Never
  work directly in the main checkout or on main/master.
- Copy the main checkout's .idea/ folder into the new worktree (IDE config is
  git-ignored and does not carry over into fresh worktrees). Never stage or
  commit .idea/ or any of its contents.
- Never start implementation on main/master. Always create a feature branch
  for any plan or task before writing code.
- Base new feature branches on main/master unless explicitly told otherwise.
- Commit all work to the feature branch; leave main untouched.
- When a task or plan is complete, push the feature branch to origin. Do not
  present the finishing-a-development-branch menu; pushing to origin is the
  expected completion flow.
- Never merge the feature branch into main/master yourself. Stop after pushing
  the branch and let the human review it. Only merge when the human explicitly
  asks you to merge.
- After merging into main/master, push main/master to origin.
- After a feature branch is merged into main/master, delete its worktree
  (worktrees under .worktrees/ are disposable).

## Working preferences
- Write tests only when explicitly asked (in the plan, or by the human).
  Never create additional tests on your own initiative, including regression
  tests for new code.
- Do not volunteer refactors or fixes. Surface the issue or option and let the
  human decide whether to implement it. Implement only what the human green-lights.
- Specs and implementation plans are living documents, not contracts. When the
  human requests a deviation mid-execution, implement it directly and note the
  deviation in the report instead of treating it as a spec violation.

## Build environment
- Implementing and reviewing subagents must NOT attempt to run, fix, or
  debug the build (`./mvnw compile`, `./mvnw test`, etc.). The human owns
  compilation and verifies it later. Skip build/compile verification steps
  and note in reports that compilation was skipped per this instruction.
- Terraform usage is limited to `terraform validate` only. Never run
  `terraform plan`, `terraform apply`, `terraform destroy`, or any other
  command that creates, changes, or deletes infrastructure or Terraform
  state. Inspect deployed resources via read-only AWS CLI calls only
  (`aws ecs/efs/ssm/elbv2 describe/get/list`, etc.).
