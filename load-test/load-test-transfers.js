import http from 'k6/http';
import { check, sleep } from 'k6';

const BASE_URL_ACCOUNT = 'http://localhost:8081/api';
const BASE_URL_PAYMENT = 'http://localhost:8080/api';

export const options = {
    vus: 20,
    iterations: 1000,
    thresholds: {
        http_req_duration: ['p(95)<1000'], // p95 меньше 1с — подстрой под свои реальные цифры
        http_req_failed: ['rate<0.01'],    // меньше 1% ошибок
    },
};

// выполняется один раз перед стартом теста — забираем ID уже засеянных аккаунтов
export function setup() {
    const res = http.get(`${BASE_URL_ACCOUNT}/accounts/ids`);
    check(res, { 'accounts fetched': (r) => r.status === 200 });

    const accountIds = JSON.parse(res.body);
    if (accountIds.length < 2) {
        throw new Error('Недостаточно аккаунтов для теста — запусти seed-скрипт сначала');
    }

    console.log(`Загружено ${accountIds.length} аккаунтов для теста`);
    return { accountIds };
}

// основной сценарий — один VU выполняет это в цикле iterations раз
export default function (data) {
    const { accountIds } = data;

    const fromIndex = Math.floor(Math.random() * accountIds.length);
    let toIndex = Math.floor(Math.random() * accountIds.length);
    while (toIndex === fromIndex) {
        toIndex = Math.floor(Math.random() * accountIds.length);
    }

    const payload = JSON.stringify({
        fromAccountId: accountIds[fromIndex],
        toAccountId: accountIds[toIndex],
        amount: 100,
        currency: 'KZT',
    });

    const res = http.post(`${BASE_URL_PAYMENT}/transfers`, payload, {
        headers: { 'Content-Type': 'application/json' },
    });

    check(res, {
        'status is 202': (r) => r.status === 202,
    });

    sleep(0.1); // небольшая пауза между запросами одного VU, чтобы не долбить впритык
}

// печатает сводку после теста прямо в консоль
export function handleSummary(data) {
    return {
        stdout: JSON.stringify({
            requests: data.metrics.http_reqs.values.count,
            failed_rate: data.metrics.http_req_failed.values.rate,
            duration_p50: data.metrics.http_req_duration.values['p(50)'],
            duration_p95: data.metrics.http_req_duration.values['p(95)'],
            duration_p99: data.metrics.http_req_duration.values['p(99)'],
        }, null, 2),
    };
}
