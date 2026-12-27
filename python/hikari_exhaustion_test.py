
import requests
import time
from concurrent.futures import ThreadPoolExecutor, as_completed

URL = "http://localhost:8082/api/sre/hikari/hold?seconds=20"

TOTAL_REQUESTS = 20
MAX_WORKERS = 20

def trigger_request(request_id):
    start_time = time.time()

    try:
        response = requests.get(URL, timeout=30)
        duration = time.time() - start_time

        return (
            f"Request {request_id:02d} | "
            f"HTTP {response.status_code} | "
            f"Time: {duration:.2f}s | "
            f"Response: {response.text}"
        )

    except requests.exceptions.RequestException as e:
        duration = time.time() - start_time

        return (
            f"Request {request_id:02d} | FAILED | "
            f"Time: {duration:.2f}s | Error: {e}"
        )


if __name__ == "__main__":

    print("=" * 60)
    print("HIKARICP CONNECTION POOL EXHAUSTION TEST")
    print("=" * 60)

    print(f"Target URL      : {URL}")
    print(f"Total Requests  : {TOTAL_REQUESTS}")
    print(f"Concurrent Users: {MAX_WORKERS}")
    print("\nStarting load test...\n")

    start = time.time()

    with ThreadPoolExecutor(max_workers=MAX_WORKERS) as executor:

        futures = [
            executor.submit(trigger_request, i)
            for i in range(1, TOTAL_REQUESTS + 1)
        ]

        for future in as_completed(futures):
            print(future.result())

    print("\n" + "=" * 60)
    print(f"TEST COMPLETED in {time.time() - start:.2f} seconds")
    print("=" * 60)
