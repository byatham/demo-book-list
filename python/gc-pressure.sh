
#!/bin/bash

URL="http://localhost:8082/sre/gc/allocate?mb=60"
TOTAL_REQUESTS=20
DELAY=2

echo "Starting GC pressure test..."
echo "URL: $URL"
echo "Total requests: $TOTAL_REQUESTS"

for ((i=1; i<=TOTAL_REQUESTS; i++))
do
    echo "================================="
    echo "Request: $i / $TOTAL_REQUESTS"

    curl -s -w "\nHTTP Status: %{http_code} | Time: %{time_total}s\n" "$URL"

    sleep "$DELAY"
done

echo "GC pressure test completed."
