[← Portfolio](../README.md)

# MindBridge

A focus and reflection app for students who sit down to study and need help deciding where to begin.

![MindBridge, student focus and reflection](../assets/mindbridge-card.svg)

### One small step

A student can write an achievable first action, such as “Open the assignment and read one line.” After trying it, they can record whether it helped. Saving those steps in the browser is an explicit choice.

The focus timer follows the same design principle. Finishing a timer tells the app that time has elapsed. The student decides whether they met their goal and whether to turn that reflection into a journal entry.

### How the app remembers

The JavaScript frontend supports a guest workflow. The Python and FastAPI backend handles account-scoped journals, with SQLAlchemy for storage and Alembic for database migrations. Guest records can be imported into an account explicitly.

A Playwright scenario follows the small-step journey through feedback, optional browser storage and a page reload. It checks whether the chosen step is still there when the student returns.

*Private, AI-assisted student project in development.*

### When a second task interrupts a session

If a student opens a planner task while a timer is paused, silently replacing the original goal would lose context. MindBridge keeps the original goal until the student finishes the session and handles the review.

| Current state | Expected behavior when selecting a planner task |
| --- | --- |
| Idle | Start the selected time block and copy the task title into the focus goal. |
| Running or paused | Keep the current goal and timer. |
| Waiting for reflection | Keep the review open. |

The following excerpt from the frontend test uses a simulated page. It starts a 15-minute block and checks what happens when another task tries to take over.

```js
assert(ctx.mbStartPlannerTask({ title: 'Send email', step: 'Write greeting' }, 15))
assert.equal(timerState, 'running')
assert.equal(nodes.get('timer-minutes').value, '15')
assert(!ctx.mbStartPlannerTask({ title: 'Other', step: '' }, 10))
assert.equal(nodes.get('mb-focus-goal').value, 'Send email')
```
