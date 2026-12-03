# Data for programs

[User Guide](README.md) › Data for programs

DTM serves some of its data as JSON, for scripts, dashboards and other applications. These
endpoints are what DTM's own pages use for pickers and lists; they are read-only, and anyone can
use them without logging in. For report numbers not listed here, use a report's **Excel** or
**CSV** export (see [Reports](reports.md)).

Each address below is relative to DTM's, such as `https://ace.jlab.org/dtm` at JLab:

```
curl 'https://ace.jlab.org/dtm/data/events'
```

For tools, the same is described in OpenAPI at `/openapi.yaml`, such as
`https://ace.jlab.org/dtm/openapi.yaml`, in versions after 5.12.0.

## Responses

Every endpoint answers `GET` requests with a JSON object:

| Field | Value |
|---|---|
| `stat` | `ok`, or `fail` if the request could not be served. |
| `data` | With `ok`, an array of results. |
| `error` | With `fail`, the reason. |
| `total_records` | `/data/components` only: the number of matches, for paging. |

A failed request still has HTTP status 200, so check `stat`. The exception is
`/data/trend` without both dates, which returns an HTTP 500 error page instead.

IDs are numbers. Times are text in JLab's local time (America/New_York), such as
`2026-11-30T14:05`; a time that hasn't happened yet, such as an open event's time up, is an empty
string, or `null` in `/data/incidents`.

To pass a parameter more than once, repeat it: `category_id=3&category_id=7`.

## Endpoints

| Endpoint | Returns |
|---|---|
| [`/data/events`](#events) | Open events, or one event, with their incidents. |
| [`/data/incidents`](#incidents) | Incidents, longest first. |
| [`/data/references`](#references) | An incident's logbook references. |
| [`/data/trend`](#trend) | Downtime, availability, MTTR and MTBF over time. |
| [`/data/types`](#types) | The event types. |
| [`/data/systems`](#systems) | Systems, by category. |
| [`/data/components`](#components) | Components, by category, system or name. |

### Events

`/data/events` returns the [events](concepts.md#events-and-incidents) that are open now, or, with
`event_id` or `incident_id`, the matching event whether it is open or closed. Results are ordered
by event type.

| Parameter | Meaning |
|---|---|
| `event_type_id` | Only events of this [type](#types). |
| `event_id` | Only this event. |
| `incident_id` | Only the event this incident belongs to. |

Each event has:

| Field | Value |
|---|---|
| `id` | The event's ID. |
| `title` | Its title. |
| `duration` | How long it has lasted so far, as text, such as `2 hours 15 minutes`. |
| `escalation` | `0`, `1` after 2 hours, or `2` after 4 hours down. |
| `event_type_id`, `event_type_abbreviation` | Its type. |
| `time_down`, `time_up` | When it started and ended; `time_up` is empty while it is open. |
| `incidents` | Its incidents, each with `id`, `title`, `time_down`, `time_up`, `system_id` and `component_id` (`0` if none). |

```
curl 'https://ace.jlab.org/dtm/data/events?event_type_id=1'
```

### Incidents

`/data/incidents` returns incidents, longest first, 10 at a time unless you set `max`.

| Parameter | Meaning |
|---|---|
| `id` | Only this incident. |
| `title` | Only incidents whose title contains this text, ignoring case. |
| `max` | How many to return; 10 if left out. |
| `offset` | How many to skip, for the next page; 0 if left out. |

Each incident has `id`, `title`, `summary`, `time_down`, `time_up` (`null` while it is open),
`component` (the component's name) and `event_id`.

```
curl 'https://ace.jlab.org/dtm/data/incidents?title=klystron&max=50'
```

### References

`/data/references?id=<incident ID>` returns the logbook entries that refer to that incident,
each with its `lognumber` and `title`. DTM reads them from the JLab logbook when you ask, so this
fails if the logbook can't be reached. `id` is required.

### Trend

`/data/trend` returns the numbers of the [Trend report](reports.md): downtime and availability
for blocked-beam events and FSD trips, one record per bin.

| Parameter | Meaning |
|---|---|
| `start` | Required. The start, inclusive, as `dd-MMM-yyyy HH:mm` in JLab's local time, such as `01-Nov-2026 07:00`. |
| `end` | Required. The end, exclusive, in the same form. |
| `size` | The bin size: `day` (if left out), `week`, `month`, `quarter` or `year`, or `none` for one bin covering the whole range. At most 12 bins. |

Each record has `bin` (the bin's start date, `yyyy-MM-dd`) and these numbers, in hours unless
noted:

| Field | Value |
|---|---|
| `overall-downtime` | Event and trip downtime together, at most the bin's length. |
| `overall-uptime` | Scheduled program time less trip and event downtime. |
| `overall-availability` | `overall-uptime` as a percentage of program time. |
| `trip-downtime`, `trip-count` | FSD trips of 5 minutes or less. |
| `trip-mttr`, `trip-mtbf` | Mean time to recover from, and between, trips. |
| `trip-availability` | Program time less trip downtime, as a percentage of program time. |
| `event-downtime`, `event-count` | Blocked-beam events, counted within the bin. |
| `event-mttr`, `event-mtbf` | Mean time to recover from, and between, events. |
| `event-availability` | Program time less event downtime, as a percentage of program time. |

Program time comes from the beam schedule; with none scheduled, the availabilities are 0.

```
curl -G 'https://ace.jlab.org/dtm/data/trend' --data-urlencode 'start=01-Jan-2026 07:00' \
  --data-urlencode 'end=01-Jul-2026 07:00' --data-urlencode 'size=month'
```

### Types

`/data/types` returns the [event types](concepts.md#event-types), each with `id`, `name`,
`description` and `abbreviation`. It takes no parameters.

### Systems

`/data/systems` returns systems, each with `id`, `name` and `category_id`. With no parameters it
returns every system that isn't archived.

| Parameter | Meaning |
|---|---|
| `category_id` | Only systems in these categories or the categories under them; may be repeated. |
| `system_id` | Only this system. |
| `component_id` | Only this component's system. |
| `archived` | `YES` to include archived systems, `EXCLUSIVELY` for only archived ones. |
| `accept` | `plain` for plain text, one `name - id` per line, instead of JSON. |

With `system_id` or `component_id`, only the first `category_id` is used.

### Components

`/data/components` returns components, by name, each with `id`, `name` and `system_id`, and
`total_records`. It returns none unless you give at least one of `category_id`, `system_id`,
`component_id`, `q` or `max`.

| Parameter | Meaning |
|---|---|
| `category_id` | Only components in these categories or the categories under them; may be repeated. |
| `system_id` | Only components of these systems; may be repeated. |
| `component_id` | Only this component. |
| `q` | Only components whose name contains this text, ignoring case. |
| `archived` | `YES` to include archived components, `EXCLUSIVELY` for only archived ones. |
| `max` | How many to return; all if left out. |
| `offset` | How many to skip, for the next page. |
| `accept` | `plain` for plain text, one `name - id` per line, instead of JSON. |

```
curl 'https://ace.jlab.org/dtm/data/components?q=klys&max=20'
```

`/data/systems` and `/data/components` also return plain text when the request's `Accept`
header lists `text/plain` before `application/json`.
