#!/usr/bin/env python3
"""Group replay samples without conflating rate samples with independent players."""
import argparse
import csv
from collections import defaultdict
import statistics
import sys


def summarize(source, target):
    groups = defaultdict(list)
    by_case = defaultdict(dict)
    for row in csv.DictReader(source):
        grouped_by = row['mode'], row['profile'], row['policy'], int(row['fps']), int(row['horizon_s'])
        groups[grouped_by].append(row)
        key = grouped_by[:3] + grouped_by[4:] + (row['seed'],)
        by_case[key][int(row['fps'])] = int(row['survived'])
    if not groups:
        raise ValueError('Expected input with at least one replay row')
    writer = csv.writer(target, lineterminator='\n')
    writer.writerow(('mode', 'profile', 'policy', 'fps', 'horizon_s', 'n',
                     'survival_pct', 'median_first_contact_ms_observed',
                     'median_first_life_loss_ms_observed', 'median_death_ms_observed',
                     'median_near_awards', 'median_score', 'median_neon',
                     'paired_survival_disagreement_60_90_120'))
    for key, rows in sorted(groups.items()):
        observed_median = lambda field: statistics.median(seen) if (
            seen := [int(row[field]) for row in rows if int(row[field]) >= 0]) else ''
        disagreements = 0
        paired = 0
        for row in rows:
            rates = by_case[key[:3] + key[4:] + (row['seed'],)]
            if len(rates) == 3:
                paired += 1
                disagreements += len(set(rates.values())) > 1
        writer.writerow((*key, len(rows), round(100 * sum(int(r['survived']) for r in rows) / len(rows), 1),
                         observed_median('first_contact_ms'), observed_median('first_loss_ms'),
                         observed_median('death_ms'), observed_median('near_awards'),
                         observed_median('score'), observed_median('neon'),
                         f'{disagreements}/{paired}' if paired else ''))


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('csv', type=argparse.FileType('r'), nargs='?', default=sys.stdin)
    args = parser.parse_args()
    summarize(args.csv, sys.stdout)
