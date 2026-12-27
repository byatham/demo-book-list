
import requests
import time

URL = "http://localhost:8082/api/students"
TOTAL_REQUESTS = 200

for i in range(1, TOTAL_REQUESTS + 1):

    print(f"\nRequest #{i}")

    start = time.time()

    try:
        response = requests.get(URL, timeout=30)

        end = time.time()
        duration = end - start

        print("HTTP Status:", response.status_code)
        print("Response Time:", round(duration, 2), "seconds")
        print("Response:", response.text)

    except requests.exceptions.RequestException as e:
        print("API Error:", e)

print("\nCompleted all requests!")
