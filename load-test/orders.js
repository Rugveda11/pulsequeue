
import http from 'k6/http';
import { check } from 'k6';

export const options = {
  vus: 10,
  duration: '30s',

  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<1000'],
  },
};

export default function () {
  const key = `k6-${__VU}-${__ITER}-${Date.now()}`;

  const payload = JSON.stringify({
    customerId: `customer-${__VU}`,
    amount: 1250.50,
  });

  const response = http.post(
      'http://localhost:8080/api/v1/orders',
      payload,
      {
        headers: {
          'Content-Type': 'application/json',
          'Idempotency-Key': key,
        },
      }
  );

  check(response, {
    'order accepted': (r) => r.status === 202,
    'order id returned': (r) => !!r.json('orderId'),
  });
}
