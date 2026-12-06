
import http from 'k6/http';
import { check } from 'k6';

export const options = {
  scenarios: {
    load_test: {
      executor: 'constant-arrival-rate',
      rate: 100,
      timeUnit: '1s',
      duration: '2m',
      preAllocatedVUs: 100,
      maxVUs: 200,
    },
  },
};

export default function () {
  const response = http.get(
    'http://host.docker.internal:8082/actuator/health'
  );

  check(response, {
    'Status is 200': (r) => r.status === 200,
  });
}
