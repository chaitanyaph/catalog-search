#!/usr/bin/env python3
"""Fires N sequential broad searches at the running API and prints p50/p95/max.

usage: python3 scripts/benchmark.py [base_url] [runs]
"""
import statistics
import sys
import time
import urllib.request

base = sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8080"
runs = int(sys.argv[2]) if len(sys.argv) > 2 else 60

# a mix of broad queries - blank, short prefixes, category filter, a deep-ish page
queries = ["", "q=i", "q=item", "q=item%200", "category=TOOLS", "q=a&category=ELECTRONICS", "page=500"]


def hit(qs):
    start = time.perf_counter()
    with urllib.request.urlopen(f"{base}/api/products/search?{qs}") as res:
        res.read()
    return (time.perf_counter() - start) * 1000


for qs in queries:  # warm up
    hit(qs)

timings = sorted(hit(queries[i % len(queries)]) for i in range(runs))
p95 = timings[max(0, int(round(0.95 * len(timings))) - 1)]
print(f"runs={runs} p50={statistics.median(timings):.1f}ms p95={p95:.1f}ms max={timings[-1]:.1f}ms")
