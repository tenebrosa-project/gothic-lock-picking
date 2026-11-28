#!/usr/bin/env python3
"""Validate a gothiclockpicking JSON profile: limits, solvability, minimum moves.

The logic mirrors LockpickProfile.java: plates range from -3 to 3, the goal is
all zeros, links go from -> to, and a move is rejected if any plate hits a wall.
"""

import argparse
import itertools
import json
import sys

MAX_POS = 3
BASE = 2 * MAX_POS + 1


def encode(pos):
    code = 0
    for p in pos:
        code = code * BASE + (p + MAX_POS)
    return code


def decode(code, n):
    out = [0] * n
    for i in range(n - 1, -1, -1):
        out[i] = code % BASE - MAX_POS
        code //= BASE
    return out


def neighbors(code, links, n):
    pos = decode(code, n)
    for plate in range(n):
        row = links[plate]
        for direction in (-1, 1):
            nxt = [pos[j] + row[j] * direction for j in range(n)]
            if any(p < -MAX_POS or p > MAX_POS for p in nxt):
                continue
            yield encode(nxt)


def min_moves(start, links):
    """Minimum moves to all zeros, or -1 if the state is unreachable."""
    n = len(start)
    goal = encode([0] * n)
    source = encode(start)
    if source == goal:
        return 0

    # Two-way BFS: the graph is undirected (every move is reversible).
    dist_a = {source: 0}
    dist_b = {goal: 0}
    front_a = {source}
    front_b = {goal}
    while front_a and front_b:
        if len(front_a) > len(front_b):
            front_a, front_b = front_b, front_a
            dist_a, dist_b = dist_b, dist_a
        new_front = set()
        for code in front_a:
            depth = dist_a[code] + 1
            for nxt in neighbors(code, links, n):
                if nxt in dist_b:
                    return depth + dist_b[nxt]
                if nxt not in dist_a:
                    dist_a[nxt] = depth
                    new_front.add(nxt)
        front_a = new_front
    return -1


def removed_variant(start, links, count):
    """Mirrors withRemovedLinks(): remove the first links that keep the lock solvable."""
    candidates = [(i, j) for i in range(len(links))
                  for j in range(len(links)) if i != j and links[i][j] != 0]
    for take in range(min(count, len(candidates)), 0, -1):
        for combo in itertools.combinations(range(len(candidates)), take):
            work = [row[:] for row in links]
            removed = []
            for idx in combo:
                i, j = candidates[idx]
                work[i][j] = 0
                removed.append((i, j))
            if min_moves(start, work) >= 0:
                return work, removed
    return links, []


def parse_profile(path):
    with open(path, encoding="utf-8") as f:
        raw = json.load(f)
    errors = []

    start = raw.get("start")
    if not isinstance(start, list) or not 2 <= len(start) <= 8:
        errors.append("start must be an array of 2..8 numbers")
        return raw, None, errors
    if any(not isinstance(p, int) or abs(p) > MAX_POS for p in start):
        errors.append("each start position must be an integer from -3 to 3")

    n = len(start)
    links = [[1 if i == j else 0 for j in range(n)] for i in range(n)]
    raw_links = raw.get("links", {})
    if not isinstance(raw_links, dict):
        errors.append("links must be an object")
        raw_links = {}
    for from_key, row in raw_links.items():
        try:
            i = int(from_key)
        except (TypeError, ValueError):
            errors.append(f"non-numeric links key: {from_key!r}")
            continue
        if not 0 <= i < n:
            errors.append(f"links: nonexistent plate {i}")
            continue
        if not isinstance(row, dict):
            errors.append(f"links.{from_key} must be an object")
            continue
        for to_key, factor in row.items():
            try:
                j = int(to_key)
            except (TypeError, ValueError):
                errors.append(f"non-numeric key links.{from_key}.{to_key}")
                continue
            if not 0 <= j < n:
                errors.append(f"links.{from_key}: nonexistent plate {j}")
                continue
            if not isinstance(factor, int):
                errors.append(f"links.{from_key}.{to_key} must be an integer")
                continue
            links[i][j] = factor
            if abs(factor) > 2:
                errors.append(f"links.{from_key}.{to_key}={factor}: |factor|>2 quickly hits a wall")

    for entry in raw.get("loot", []):
        if isinstance(entry, dict) and "slot" in entry:
            slot = entry["slot"]
            if isinstance(slot, int) and not (0 <= slot < 27):
                errors.append(f"loot.slot={slot}: valid values are 0..26")

    mode = raw.get("mode")
    if mode is None:
        errors.append("mode is not set: JSON defaults to personal, specify it explicitly")
    elif str(mode).lower() not in ("personal", "shared"):
        errors.append(f"unknown mode={mode!r}")

    return (start, links), errors


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("files", nargs="+", help="path to a JSON profile")
    args = parser.parse_args()

    failed = False
    for path in args.files:
        try:
            (start, links), errors = parse_profile(path)
        except (OSError, json.JSONDecodeError) as e:
            print(f"{path}: ERROR: {e}")
            failed = True
            continue

        print(f"=== {path}")
        for error in errors:
            print(f"  ERROR: {error}")
        if errors or start is None:
            failed = True
            continue

        n = len(start)
        independent = [i for i in range(n) if all(links[i][j] == 0 for j in range(n) if j != i)]
        base_moves = min_moves(start, links)
        print(f"  plates: {n}; independent: {len(independent)} {independent}")
        if base_moves < 0:
            print("  ERROR: start is unreachable from the solved state — the lock cannot be opened")
            failed = True
            continue
        print(f"  minimum moves (skill 0): {base_moves}")

        for skill, count in ((1, 1), (2, 2)):
            variant, removed = removed_variant(start, links, count)
            variant_moves = min_moves(start, variant)
            note = ", ".join(f"{i}->{j}" for i, j in removed) or "none"
            print(f"  skill {count}: {variant_moves} moves; links removed: {note}")
        print()

    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
