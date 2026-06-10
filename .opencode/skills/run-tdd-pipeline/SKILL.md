---
name: run-tdd-pipeline
description: Used when compiling, initializing, or validating TDD unit test suites.
compatibility: opencode
---

## Expected Workflow Execution
1. Isolate the target module file and its accompanying test file.
2. Execute the test locally using the runtime environment interface.
3. If failures occur, parse the terminal error payload and provide a targeted refactoring plan.
