---
title: "Media Index and Filesystem Consistency"
description: "How LensLock stores recordings, how the Room video index is built and reconciled, and when stale entries disappear."
date: 2026-12-13
author: LensLock
category: Engineering
tags:
  - Android
  - Room
  - SQLite
  - Storage
  - Media
---

# Media Index and Filesystem Consistency

## TL;DR

- Recording bytes live on the filesystem.
- Room is a disposable SQLite index of media files, not storage for videos.
- The filesystem is the source of truth.
- Normal refresh is a custom delta scan, not an Android framework API.
- A recording is indexed when a scan sees it, not when the recording service finishes writing it.
- External moves/deletes are safe for completed recordings; stale rows are removed by the next reconciliation.
- Trash is the exception: its JSON metadata must stay with its files.

## Storage Components

| Data | Location | Authoritative? |
| --- | --- | --- |
| Recordings | `Android/data/<package>/files/<brand>/...` or SAF tree | Yes |
| Video index | Room `video_index.db` | No, disposable |
| Settings | `shared_prefs/app_prefs.xml` and small side prefs | Yes for settings |
| Trash files | `Android/data/<package>/files/Trash/` | Physical data |
| Trash mapping | Internal `files/trash_metadata.json` | Yes for trash listing |
| Durations/thumbnails | Cache and Room columns | No, regenerable |

The root build uses package `com.lenslock.root.beta` and brand directory `LensLockRoot`.
The non-root build uses its own package and brand directory.

## The Room Index

There is one app-specific Room database:

- File: `databases/video_index.db`
- Table: `video_index`
- Granularity: one row per media file, including images.

Important columns:

- `uri_string` — unique key for the file URI/path
- `display_name`, `file_size`, `last_modified`
- `duration_ms`, `duration_resolved`
- `category`, `media_type`, subtype columns
- `thumbnail_path`
- `is_temporary`
- `finalized`, `retry_after` — Hybrid MP4 repair state

Room is Android's SQLite wrapper. The data is ordinary SQLite.

## When Rows Are Added

Rows are inserted by scans, not by the recording service.

1. Recording finishes and the MP4 is written.
2. `RecordingService` broadcasts recording completion.
3. Records or Home marks the index stale.
4. A later scan builds an entity from each file on disk.
5. Unknown URIs are inserted with `insertOrReplaceAll`.

If the database is empty, the first Records load performs a full scan before painting.
If the database is missing, Room creates an empty one; the next suitable load rebuilds it.

## When Rows Are Modified

- File size or `lastModified` changed: the scan replaces the row.
- File renamed or moved: old URI is deleted, new URI is inserted.
- Duration discovered by FFprobe/enrichment: `duration_ms` is updated.
- Self-healing checks a pending Hybrid MP4: `finalized`/`retry_after` are updated.
- Category/subtype is recalculated from folder and filename during a scan.

Change detection is path/URI + size + `lastModified`. There is no content hash.
An in-place replacement that preserves both size and mtime can be missed.

## When Rows Are Deleted

- External delete or move out of a scanned folder: a delta scan deletes the missing URI.
- Delete through LensLock: the file moves to app Trash and `removeFromIndex()` deletes the row.
- Restore from Trash: the file gets a new URI and is inserted on a later scan.
- Full reindex: `deleteAll()` followed by a scan; not the normal path.
- Database removed, corrupted, or reset by a destructive migration: the table is empty and a full scan rebuilds it.

## Index Operations

| Operation | What it does |
| --- | --- |
| `invalidateIndex()` | Marks the index dirty and removes the saved directory fingerprint. Does not scan or change the UI. |
| `getVideos()` | Reads the DB; if dirty, runs a forced full-tree delta scan. If the DB is empty, runs a full scan and inserts. |
| `deltaScan()` | Custom application logic: scans disk, compares URIs/size/mtime against the DB, inserts/updates/deletes rows. |
| `scheduleRecordsDeltaScan()` | Posts a delayed background delta scan. Scheduling only; no scan yet. |
| `loadRecordsList()` | Loads Records data, chooses DB fast path or cold scan, and paints the list. |
| `applyActiveFilterToUi()` | Applies the current item list/filter to the RecyclerView. This is the UI refresh. |

The delta scan is not an Android API. Android supplies file access, SAF, `FileObserver`, and SQLite; the diff/reconciliation algorithm is LensLock code.

## When Reconciliation Runs

| Trigger | Behaviour |
| --- | --- |
| App process start | Opens/creates the DB and registers the Room observer. No scan. |
| First Records load, DB empty | Full scan before the list is painted. |
| First Records load, DB has rows | Reads DB immediately, paints, then schedules a delta scan 1.2s after first paint. |
| Records tab re-entry | `onHiddenChanged(false)` schedules a background delta scan 1.2s after entry if the list already has items. |
| Pull-to-refresh on Records | Marks the index dirty and schedules a delta scan immediately (`0ms`). |
| Recording/broadcast invalidation | Next load consumes the dirty flag and scans before returning fresh data. |
| FileObserver event | Covers the internal recordings tree while Records is started; requests a reload, which paints the DB and schedules a delta scan 1.2s later. |
| SAF/custom storage | No file observer; reconciliation waits for a Records load, tab re-entry, or pull-to-refresh. |
| Plain app resume with Records loaded | Does not automatically delta-scan. Switch tabs or pull to refresh. |

The scheduled delta scan is skipped when the stored directory fingerprint still matches and the scan was not forced.

Self-healing is separate: it only examines rows marked as unfinalized MP4s. It does not delete rows for missing ordinary recordings.

## Stale Entries

The index does not check file existence on every read. A missing file can therefore appear in Records until one of these happens:

1. Records tab is re-entered.
2. Records is pulled to refresh.
3. A file-observer event triggers a reload.
4. An invalidation is followed by a load.
5. Records is reopened and the post-first-paint delta scan runs.

Timing after a trigger:

- Database paint can be immediate and still contain the stale row.
- The background delta scan normally starts `1.2s` after first paint/tab entry.
- The UI updates again after that scan completes; a large library or SAF scan takes longer.
- Pull-to-refresh starts the scan immediately, but the scan duration still applies.

Opening only Home may continue to show stale counts because Home reads index stats unless the index was already invalidated.

## External Automation Rules

Safe:

- Move or delete **completed** recordings outside the scanned tree.
- Move completed recordings between scanned folders; they are reindexed at the new URI.
- Delete `video_index.db` and duration/thumbnail caches; they are rebuilt.
- Let LensLock reconcile instead of editing the database.

Avoid:

- Moving/deleting the file currently being recorded or finalized.
- Modifying `Trash/` without keeping `trash_metadata.json` consistent.
- Editing `video_index.db` manually.
- Deleting `app_prefs.xml` unless losing settings is intended.

## Trash Exception

Trash is tracked by internal `files/trash_metadata.json`, not rebuilt from the Trash directory.

- Delete a trash file externally: the stale JSON entry remains until a delete/auto-delete operation removes it.
- Add a file to Trash externally: LensLock ignores it until metadata exists.
- Delete/corrupt the metadata: files remain but are invisible to the trash UI.

Keep Trash files and `trash_metadata.json` together.
