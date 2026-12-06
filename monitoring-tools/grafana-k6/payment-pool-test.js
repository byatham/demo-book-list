
import http from 'k6/http';

export const options = {
  vus: 15,
  duration: '40s',
};

export default function () {
  http.post(
    'http://host.docker.internal:8082/api/sre/payments/simulate?delayMs=15000'
  );
}
