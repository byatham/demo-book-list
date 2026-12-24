
import http from 'k6/http';
import { check } from 'k6';

export const options = {
  scenarios: {
    load_test: {
      executor: 'constant-arrival-rate',
      rate: 100000,
      timeUnit: '1s',
      duration: '2m',
      preAllocatedVUs: 100,
      maxVUs: 100000,
    },
  },
};

export default function () {
  const response = http.get(
    'http://mybook-loadb-1290526431.ap-south-1.elb.amazonaws.com/actuator/health'
  );

  check(response, {
    'Status is 200': (r) => r.status === 200,
  });
}
