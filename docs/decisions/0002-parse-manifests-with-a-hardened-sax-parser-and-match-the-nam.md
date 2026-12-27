# Parse manifests with a hardened SAX parser and match the namespace by URI

Status: accepted (generated, pending human review)

## Context

Manifests may be crafted, may use any prefix for the android namespace, and the audit must report line numbers.

## Decision

Use the JDK namespace-aware SAX parser with DOCTYPE disallowed and secure processing, keep only attributes whose URI is http://schemas.android.com/apk/res/android, take lines from the SAX locator, and limit size and depth. Binary manifests are refused by their magic bytes.

## Consequences

No external entity is ever read and no dependency is needed. Reported lines are where a start tag ends, so a multi-line tag reports its last line. Binary AXML decoding stays out of scope.
