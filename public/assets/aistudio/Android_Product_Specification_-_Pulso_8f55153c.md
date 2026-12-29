# Product Specification: Personal Organization, Habit Tracking & Journaling App

## 1. Context & Objective
Build a local-first, single-user personal organization and self-improvement application focused on **zero-friction capture**, **realistic habit discipline**, and **unified daily reflection**.

The app integrates four core pillars into one cohesive experience:
1. **Tasks**: Rapid ticket-style capture of school/personal assignments with step chains and full historical completion tracking.
2. **Folders & Subjects**: Flexible time-based grouping ("Folders", not hardcoded to "Semesters") containing unique subjects with colors and base priorities, supporting clean archiving and historical exploration.
3. **Habits**: Evidence-based daily routines organized in manually reorderable vertical sequences, grouped into switchable weekly context profiles (e.g., *Classes*, *Vacation*), with dual triggers, full vs. minimum goals, optional A/B branching (max 2 routes), and non-punitive consistency scoring.
4. **Journal**: Minimalist daily entry (title, 1–5 mood scale, Markdown notes, single photo) with an edit lock window (today and yesterday only) plus unlimited timestamped postscripts on any date.
5. **Progress**: A unified global hub combining a cross-module daily timeline calendar and aggregate metrics across Tasks, Habits, and Journal.

---

## 2. Explicit Scope Boundaries
- **No Cloud / No Auth**: Entirely offline, single-user, local persistence.
- **No Design or Stack Prescriptions**: Visual design, layout styling, component choices, architecture, and library selection are intentionally left to the implementing agent to execute using best native platform practices.
- **No Rigid Streaks or Freeform Flowcharts**: Do not implement fragile consecutive-day streaks that reset to zero on a single miss. Do not implement a 2D node-and-edge flowchart editor for habits.

---

## 3. Navigation & Screen Inventory

### Primary Navigation (4 Top-Level Destinations)
1. **Tasks**
   - Displays current active folder's tasks, segmented by `Pending` and `Completed`.
   - Displays a global counter of total completed tasks across all folders (current + archived).
   - Entry point to **Folders & Subjects Management**.
   - Entry point to **Create Task** (optimized for rapid, one-handed capture).
   - Entry point to **Task Detail / Edit**.
2. **Habits**
   - Displays the active weekly profile's habit sequence for the selected logging day (`Today` or `Yesterday`).
   - Features a discreet selector for switching/managing **Weekly Profiles** (avoid dominating the daily screen).
   - Supports one-time "Sort by Time" action and persistent manual drag-and-drop reordering.
   - Entry point to **Create Habit**.
   - Entry point to **Habit Detail / Edit**.
3. **Journal**
   - Two sub-views: `Entry` (default or opened from calendar) and `Calendar`.
   - Calendar supports switching display mode between `Mood Emoji` and `Daily Photo`.
   - Entry view enforces editability rules and exposes the **Postscripts** list on all dates.
4. **Progress**
   - Two sub-views: `Timeline` and `Metrics`.
   - Unified calendar with layer switcher (`Activity Heatmap`, `Mood`, `Photo`) and a consolidated day summary card below the calendar linking all three pillars.
   - Aggregate statistics across Tasks, Habits, Journal, Profiles, Obstacles, and Folders.

### Secondary / Modal Screens
- **Task Create / Edit Form**
- **Task Detail View** (read-only Markdown notes, interactive step checklist, complete/reopen/edit/delete actions)
- **Folders & Subjects Manager** (create folder, switch active/current folder, archive previous folders, create subjects with unique name/color, explore archived folder totals)
- **Weekly Profiles Manager** (create, rename, switch active profile)
- **Habit Create / Edit Form**
- **Habit Detail View** (shows full purpose description, reward, trigger details, A/B definitions, and 30-day smoothed consistency score)

---

## 4. Functional Requirements by Module

### 4.1 Tasks
#### Creation Flow (Strict Speed-Optimized Field Order)
1. **Title** *(Required)*: Short summary, max **30 characters**.
2. **Subject** *(Required)*: Selected from subjects belonging to the **current active folder**. Must **preselect the last used subject** to minimize taps during rapid capture.
3. **Step Chain** *(Optional, 0 to N steps)*: Max **50 characters** per step. Typing in the last available empty step field must automatically append a new empty step field below it. Individual steps can be removed.
4. **Due Date** *(Required)*: Quick-select chips (`Today`, `Tomorrow`, `+1 week`) plus a full calendar date picker.
5. **Priority** *(Included in form, optional override)*: Three levels (`Low`, `Medium`, `High`). If the user does not manually override it, inherit the default priority from the selected subject.
6. **Notes** *(Optional)*: Freeform Markdown text supporting basic formatting helpers (bold, italic, list, heading, inline code).

#### Display & Sorting Rules
- Each task item displays:
  - Subject's unique color identity (accent/background).
  - Title (prominent, left-aligned).
  - Subject name (subtitle, left-aligned).
  - **Current Step**: If the task has steps, display the **first incomplete step** (plus `completed/total` progress indicator). If there are no steps, show a direct complete action.
  - **Priority Indicator**: Compact 3-state visual indicator (e.g., horizontal traffic-light dots).
- **Grouping (Pending)**: Always grouped by due date with clear headers (`Overdue`, `Today`, `Tomorrow`, formatted date).
- **Deterministic Sort Order (Pending)**:
  1. Due date ascending (soonest first).
  2. Priority descending (`High` → `Medium` → `Low`).
  3. Step count ascending (fewest steps first).
  4. Title alphabetical ascending (case-insensitive fallback).

#### Interaction & Undo
- **Separated Touch Targets**:
  - Tapping the **step row / action zone** marks the current incomplete step as done (advancing to the next step). If it is the last incomplete step—or if the task has zero steps—it marks the entire task as completed.
  - Tapping the **task title / body** opens the **Task Detail View**.
- **Undo**: Completing a step, completing a task, or deleting a task must trigger a transient notification with an **Undo** action that restores the exact prior state.
- **Historical Retention**: Completed tasks are never deleted on completion; they store a `completedAt` timestamp to power personal statistics and archived folder browsing.

#### Task Detail View
- Displays subject badge, title, due date, priority, rendered Markdown notes, and an interactive checklist of all steps.
- Actions: `Complete` (or `Reopen` if completed), `Edit`, `Delete`.

---

### 4.2 Folders & Subjects
- **Folders** (generalized container, not hardcoded to "Semester"):
  - Fields: `id`, `name` (max 22 characters), `isCurrent` (boolean), `archivedAt` (nullable date).
  - **Invariant**: Exactly **one** folder must have `isCurrent = true` at any given time.
  - Creating a new active folder automatically archives the previous current folder (preserving all its subjects and completed tasks for historical statistics and browsing).
- **Subjects**:
  - Belong to a single Folder.
  - Fields: `id`, `folderId`, `name` (max 20 characters, **unique within folder**), `color` (hex/token, **unique within folder**), `defaultPriority` (`Low` | `Medium` | `High`).

---

### 4.3 Habits
#### Behavioral Psychology Principles
- Minimize daily cognitive load: keep habit cards compact and hide static motivational text (`description`, `reward`) inside the **Habit Detail** screen.
- Separate **effort scaling** (`Full Goal` vs. `Minimum Version` of the same habit) from **context branching** (`Option A` vs. `Option B` alternative paths for the same slot).
- Limit branching to a **hard cap of 2 options (`A` / `B`)** with **`A` preselected by default** to prevent decision fatigue.
- Support a neutral **`Pause / N/A`** status for exceptional days (travel, illness) so unfair misses do not penalize consistency or discourage the user.
- Provide optional **obstacle tagging** (`Time`, `Energy`, `Distraction`) when a user logs `No` for lightweight self-diagnosis.

#### Habit Fields
- **Title** *(Required)*: Max **30 characters**.
- **Description ("Why")** *(Optional)*: Long-term purpose (visible in Detail/Edit only).
- **Dual Independent Triggers** *(Both optional)*:
  - **Exact Time**: Clock time (`HH:mm`).
  - **Context / Event Trigger**: Freeform text input supplemented with quick-suggestion chips (e.g., *"On waking up"*, *"After breakfast"*, *"When arriving home"*, *"When opening laptop"*, *"After dinner"*, *"Before bed"*).
  - Card rendering displays whichever fields are populated (e.g., `07:15 · On waking up`).
- **Full Goal** *(Required)*: Standard target (e.g., *"45 min deep work"*).
- **Minimum Goal** *(Required)*: Low-energy fallback floor (e.g., *"10 min review"*).
- **Optional A/B Branch** *(Boolean toggle)*:
  - When enabled, requires `branchALabel` (default route) and `branchBLabel` (alternative route). Maximum 2 options.
- **Reward** *(Optional)*: Brief post-habit reward (visible in Detail/Edit only).
- **Assigned Profiles**: A habit can belong to one or more weekly profiles.

#### Weekly Profiles & Ordering
- **Profiles** (e.g., *Classes*, *Vacation*, *Exams*): Switchable context templates accessed via a **discreet selector** in the Habits top bar so they do not dominate the daily view.
- **Independent Ordering**: Habit sequence order (`sortOrder`) is stored on the **Profile–Habit junction** (`ProfileHabit`), allowing the same habit to sit at different positions in different profiles.
- **Drag-and-Drop**: Users reorder habits via a dedicated drag handle separated from the status/detail touch zones.
- **One-Time Sort by Time**: Provide a discreet action that rewrites `sortOrder` ascending by `timeTrigger` (habits without a time placed at the end). Subsequent manual drags remain fully preserved.

#### Daily Logging & Scoring
- Logging statuses per habit per day: `Full`, `Minimum`, `No`, `Pause`.
- Tapping the currently active status toggles it off (clears the log).
- Selecting `No` reveals optional obstacle chips: `Time`, `Energy`, `Distraction`.
- If a habit has A/B branching enabled, show a compact 2-option toggle (`A` / `B`) with `A` defaulted.
- **Logging Window**: Users can log for `Today` or `Yesterday`.
- **Consistency Score (Smoothed Habit Strength)**:
  - Computed over the last **30 days** using exponential moving average (e.g., smoothing factor `α = 0.16`):
    - `Full` = `1.0`
    - `Minimum` = `0.65`
    - `No` = `0.0`
    - `Pause` or unlogged = **ignored** (score unchanged).
  - Expressed as a percentage (`0%–100%`).

---

### 4.4 Journal
#### Daily Entry Fields
- **Date**: Primary key (`YYYY-MM-DD`).
- **Title**: Max **30 characters**.
- **Mood Scale**: Integer `1` to `5` (mapped to 5 emojis/labels from worst to best).
- **Notes**: Freeform Markdown text with optional preview toggle and basic formatting helpers.
- **Photo**: Strictly **at most one photo per day**, stored as a local compressed file reference (never raw uncompressed binary blobs inside the database).

#### Editability & Postscripts
- **Main Entry Lock**: Main entry fields (`title`, `mood`, `note`, `photo`) are editable **only for Today and Yesterday**. All older dates are strictly **read-only**.
- **Postscripts (`1-to-N`)**: Available on **every date**, including locked historical dates. Users can append unlimited short reflections, each automatically stamped with its real creation timestamp (`createdAt`).

#### Calendar Sub-View
- Monthly grid with previous/next month navigation.
- Display mode toggle:
  - `Emoji`: Shows mood emoji on days with an entry.
  - `Photo`: Renders the day's compressed photo thumbnail inside the cell.
- Visual indicator on days that contain one or more postscripts.
- Tapping any day opens that day's `Entry` view.

---

### 4.5 Progress (Unified Timeline & Metrics)
A single destination unifying all historical feedback across Tasks, Habits, and Journal.

#### Timeline Sub-View
- Monthly calendar with 3 layer modes:
  1. `Activity` *(Heatmap)*: Visual intensity level (`0–4`) computed per day from completed tasks count, logged habits (`Full`/`Minimum`), and presence of a journal entry.
  2. `Mood`: Shows the journal mood emoji per day.
  3. `Photo`: Shows the journal photo thumbnail per day.
- Selecting any date updates a **Consolidated Day Summary** below the calendar displaying:
  - Active weekly profile logged for that date.
  - Journal entry summary (emoji, title, postscript count) + shortcut to open that day in `Journal`.
  - Habit logs summary (counts of `Full`, `Minimum`, `Pause`, plus badges showing chosen `A`/`B` branch or `No` obstacle).
  - List of tasks completed on that date with their subject color indicator.

#### Metrics Sub-View
- **Top KPI Summary**: Total completed tasks (all-time), average 30-day habit consistency (%), total journal days logged.
- **Profile Comparison**: Habit completion rate (%) and total days spent per weekly profile (excluding `Pause` days).
- **Obstacle Diagnostics**: Distribution bar chart of logged `No` reasons (`Time`, `Energy`, `Distraction`).
- **Habit Strength Overview**: Each habit's 30-day percentage alongside a compact 14-day status strip (`Full`, `Minimum`, `No`, `Pause`, unlogged).
- **Tasks by Folder**: Completed task totals per folder (current and archived) with an action to inspect archived folder contents.

---

## 5. Logical Data Schema (Relational Model)

All identifiers (`id`) are unique strings or generated keys. Dates use `YYYY-MM-DD`; timestamps use ISO-8601 UTC or epoch millis.

### `Folder`
| Field | Type | Constraints / Notes |
| --- | --- | --- |
| `id` | String (PK) | Unique |
| `name` | String | Required, max 22 chars |
| `isCurrent` | Boolean | Exactly one record must be `true` |
| `archivedAt` | Date? | Nullable |

### `Subject`
| Field | Type | Constraints / Notes |
| --- | --- | --- |
| `id` | String (PK) | Unique |
| `folderId` | String (FK → Folder) | Required |
| `name` | String | Required, max 20 chars, unique per `folderId` |
| `color` | String | Hex color, unique per `folderId` |
| `defaultPriority` | Enum | `LOW` \| `MEDIUM` \| `HIGH` |

### `Task`
| Field | Type | Constraints / Notes |
| --- | --- | --- |
| `id` | String (PK) | Unique |
| `folderId` | String (FK → Folder) | Required |
| `subjectId` | String (FK → Subject) | Required |
| `title` | String | Required, max 30 chars |
| `dueDate` | Date | Required (`YYYY-MM-DD`) |
| `priority` | Enum | `LOW` \| `MEDIUM` \| `HIGH` (defaults from Subject) |
| `notes` | String | Optional Markdown |
| `completedAt` | Timestamp? | Nullable; non-null means completed |

### `TaskStep`
| Field | Type | Constraints / Notes |
| --- | --- | --- |
| `id` | String (PK) | Unique |
| `taskId` | String (FK → Task) | Cascade delete |
| `text` | String | Required, max 50 chars |
| `isDone` | Boolean | Default `false` |
| `sortOrder` | Int | Ascending order within task |

### `HabitProfile`
| Field | Type | Constraints / Notes |
| --- | --- | --- |
| `id` | String (PK) | Unique |
| `name` | String | Required (e.g., `Classes`, `Vacation`) |
| `note` | String? | Optional short context |

### `Habit`
| Field | Type | Constraints / Notes |
| --- | --- | --- |
| `id` | String (PK) | Unique |
| `title` | String | Required, max 30 chars |
| `description` | String? | Optional long-term purpose |
| `timeTrigger` | String? | Optional `HH:mm` |
| `eventTrigger` | String? | Optional freeform event/location cue |
| `fullGoal` | String | Required |
| `minGoal` | String | Required |
| `hasBranch` | Boolean | Default `false` |
| `branchALabel` | String? | Default route label (used when `hasBranch = true`) |
| `branchBLabel` | String? | Alternative route label (max 2 routes total) |
| `reward` | String? | Optional brief reward |

### `ProfileHabit` (Junction)
| Field | Type | Constraints / Notes |
| --- | --- | --- |
| `profileId` | String (FK → HabitProfile) | Composite PK with `habitId` |
| `habitId` | String (FK → Habit) | Composite PK with `profileId` |
| `sortOrder` | Int | Manual drag-and-drop position within this profile |

### `HabitLog`
| Field | Type | Constraints / Notes |
| --- | --- | --- |
| `habitId` | String (FK → Habit) | Composite PK with `date` |
| `date` | Date | `YYYY-MM-DD` |
| `status` | Enum | `FULL` \| `MIN` \| `NO` \| `PAUSE` |
| `branch` | Enum | `A` \| `B` (defaults to `A`) |
| `obstacle` | Enum? | Nullable; `TIME` \| `ENERGY` \| `DISTRACTION` (only when `NO`) |
| `profileId` | String? | Profile active on that date (for historical comparison) |

### `JournalEntry`
| Field | Type | Constraints / Notes |
| --- | --- | --- |
| `date` | Date (PK) | `YYYY-MM-DD` |
| `title` | String | Required, max 30 chars |
| `mood` | Int | Range `1..5` |
| `note` | String | Optional Markdown |
| `photoPath` | String? | Optional local compressed image file URI/path |

### `JournalPostscript`
| Field | Type | Constraints / Notes |
| --- | --- | --- |
| `id` | String (PK) | Unique |
| `entryDate` | Date (FK → JournalEntry or logical date) | Allows postscripts even if no main entry exists |
| `text` | String | Required |
| `createdAt` | Timestamp | Actual moment the postscript was added |

### App Preferences (Key–Value)
- `lastUsedSubjectId`: String
- `activeProfileId`: String

---

## 6. Key Edge Cases & Acceptance Criteria
1. **Last-Used Subject Fallback**: If `lastUsedSubjectId` does not belong to the current active folder (e.g., after archiving), default to the first subject of the current folder.
2. **Task Step Auto-Completion**: Completing the final remaining step in a task marks the task as completed (`completedAt` set). Undoing restores both the step (`isDone = false`) and task (`completedAt = null`).
3. **Subject Uniqueness**: Reject duplicate subject names or duplicate colors within the same folder. Allow reusing names/colors across *different* folders.
4. **Profile Switching**: Switching the active weekly profile does not delete or alter past `HabitLog` records from previous days.
5. **Drag-and-Drop Scope**: Reordering habits in *Profile A* must never alter their order in *Profile B*.
6. **Journal Date Lock**: Enforce `isEditable = (date == today || date == yesterday)` at the domain/data layer, while keeping `JournalPostscript` creation unrestricted for all dates.
7. **Unified Progress Consistency**: Archiving a folder moves it out of the active task creation flow while keeping all its completed tasks counted in **Progress → Metrics** and **Tasks** global totals.