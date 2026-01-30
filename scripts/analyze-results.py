#!/usr/bin/env python3

"""
Script to analyze JMeter test results and generate comparison charts.
Reads .jtl files and produces visualization and summary statistics.
"""

import pandas as pd
import matplotlib.pyplot as plt
import glob
import os
import sys
from pathlib import Path

RESULTS_DIR = './jmeter/results'
OUTPUT_DIR = './jmeter/results/analysis'

def parse_jtl_file(file_path):
    """
    Parse JMeter .jtl file and calculate performance metrics

    Args:
        file_path: Path to .jtl file

    Returns:
        Dictionary containing calculated metrics
    """
    try:
        df = pd.read_csv(file_path)

        # Calculate metrics
        total_requests = len(df)
        success_requests = len(df[df['success'] == True])
        error_rate = (total_requests - success_requests) / total_requests * 100

        # Throughput: requests per second
        total_time_seconds = df['elapsed'].sum() / 1000
        throughput = success_requests / total_time_seconds if total_time_seconds > 0 else 0

        # Response time metrics
        metrics = {
            'total_requests': total_requests,
            'success_requests': success_requests,
            'error_rate': error_rate,
            'throughput': throughput,
            'avg_response_time': df['elapsed'].mean(),
            'min_response_time': df['elapsed'].min(),
            'max_response_time': df['elapsed'].max(),
            'p50': df['elapsed'].quantile(0.50),
            'p95': df['elapsed'].quantile(0.95),
            'p99': df['elapsed'].quantile(0.99)
        }

        return metrics
    except Exception as e:
        print(f"Error parsing {file_path}: {e}")
        return None

def extract_test_info(filename):
    """
    Extract strategy and thread count from filename

    Args:
        filename: Name of result file

    Returns:
        Tuple of (strategy, threads)
    """
    parts = os.path.basename(filename).split('_')
    if len(parts) >= 2:
        strategy = parts[0]
        threads = parts[1]
        return strategy, threads
    return None, None

def generate_throughput_chart(df, output_path):
    """Generate bar chart comparing throughput across strategies"""
    pivot = df.pivot(index='threads', columns='strategy', values='throughput')

    fig, ax = plt.subplots(figsize=(12, 6))
    pivot.plot(kind='bar', ax=ax, width=0.8)

    ax.set_title('Throughput Comparison Across Strategies', fontsize=14, fontweight='bold')
    ax.set_xlabel('Concurrent Users', fontsize=12)
    ax.set_ylabel('Requests per Second', fontsize=12)
    ax.legend(title='Strategy', fontsize=10)
    ax.grid(axis='y', alpha=0.3)

    plt.tight_layout()
    plt.savefig(output_path, dpi=300, bbox_inches='tight')
    print(f"Throughput chart saved: {output_path}")

def generate_latency_chart(df, output_path):
    """Generate line chart comparing p95 latency"""
    pivot = df.pivot(index='threads', columns='strategy', values='p95')

    fig, ax = plt.subplots(figsize=(12, 6))
    pivot.plot(kind='line', ax=ax, marker='o', linewidth=2, markersize=8)

    ax.set_title('P95 Response Time Comparison', fontsize=14, fontweight='bold')
    ax.set_xlabel('Concurrent Users', fontsize=12)
    ax.set_ylabel('Response Time (ms)', fontsize=12)
    ax.legend(title='Strategy', fontsize=10)
    ax.grid(alpha=0.3)

    plt.tight_layout()
    plt.savefig(output_path, dpi=300, bbox_inches='tight')
    print(f"Latency chart saved: {output_path}")

def generate_error_rate_chart(df, output_path):
    """Generate bar chart comparing error rates"""
    pivot = df.pivot(index='threads', columns='strategy', values='error_rate')

    fig, ax = plt.subplots(figsize=(12, 6))
    pivot.plot(kind='bar', ax=ax, width=0.8)

    ax.set_title('Error Rate Comparison', fontsize=14, fontweight='bold')
    ax.set_xlabel('Concurrent Users', fontsize=12)
    ax.set_ylabel('Error Rate (%)', fontsize=12)
    ax.legend(title='Strategy', fontsize=10)
    ax.grid(axis='y', alpha=0.3)

    plt.tight_layout()
    plt.savefig(output_path, dpi=300, bbox_inches='tight')
    print(f"Error rate chart saved: {output_path}")
    def generate_summary_table(df, output_path):
    """Generate markdown summary table"""
    with open(output_path, 'w') as f:
    f.write("# Load Testing Results Summary\n\n")
    f.write("## Performance Metrics\n\n")
        # Create formatted table
        table = df[['strategy', 'threads', 'throughput', 'p50', 'p95', 'p99', 'error_rate']]
        table = table.round(2)

        f.write(table.to_markdown(index=False))
        f.write("\n\n")

        # Add analysis notes
        f.write("## Analysis Notes\n\n")
        f.write("- **Throughput**: Requests successfully processed per second\n")
        f.write("- **p50/p95/p99**: Response time percentiles in milliseconds\n")
        f.write("- **Error Rate**: Percentage of failed requests\n")

    print(f"Summary table saved: {output_path}")
    def main():
    """Main execution function"""
    print("=" * 50)
    print("JMeter Results Analysis Script")
    print("=" * 50)
    print()
    # Create output directory
    os.makedirs(OUTPUT_DIR, exist_ok=True)

    # Find all .jtl files
    jtl_files = glob.glob(f'{RESULTS_DIR}/*.jtl')

    if not jtl_files:
        print("No .jtl files found in results directory")
        sys.exit(1)

    print(f"Found {len(jtl_files)} result files")
    print()

    # Parse all results
    results = []
    for jtl_file in jtl_files:
        strategy, threads = extract_test_info(jtl_file)
        if strategy and threads:
            print(f"Parsing: {os.path.basename(jtl_file)}")
            metrics = parse_jtl_file(jtl_file)
            if metrics:
                metrics['strategy'] = strategy
                metrics['threads'] = int(threads)
                results.append(metrics)

    if not results:
        print("No valid results to analyze")
        sys.exit(1)

    # Create DataFrame
    df = pd.DataFrame(results)
    df = df.sort_values(['strategy', 'threads'])

    print()
    print("=" * 50)
    print("Generating visualizations...")
    print("=" * 50)
    print()

    # Generate charts
    generate_throughput_chart(df, f'{OUTPUT_DIR}/throughput_comparison.png')
    generate_latency_chart(df, f'{OUTPUT_DIR}/latency_comparison.png')
    generate_error_rate_chart(df, f'{OUTPUT_DIR}/error_rate_comparison.png')
    generate_summary_table(df, f'{OUTPUT_DIR}/summary.md')

    print()
    print("=" * 50)
    print("Analysis complete!")
    print("=" * 50)
    print(f"Results saved in: {OUTPUT_DIR}")
    print()
    if name == 'main':
    main()