# Copyright (c) 2026 Rachana R. All rights reserved.
#
# This file is part of Kimchii.
#
# What R8 must leave alone when it shrinks the release build.
#
# R8 deletes code it thinks nothing calls and shortens the names of what is left. That goes
# wrong for code that is only reached by name at run time. The libraries this app uses
# (Compose, Room, Ktor, kotlinx.serialization, Supabase) each bring their own rules for that,
# so nothing of theirs needs listing here. Add a rule below only if the release build crashes
# with a "class not found" or "no such method" error that the debug build does not have.

# Keep line numbers, so that a crash report from a real phone points at a line of code.
# File names are replaced by the word "SourceFile"; the Play Console turns the report back
# into real names using the mapping file that is uploaded with every release.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
