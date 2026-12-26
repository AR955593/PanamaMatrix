#include "panamamatrix_math.h"
#include <math.h>

static float pm_norm_cdf(float x) {
    const float inv_sqrt_2 = 0.7071067811865475f;
    float abs_x = fabsf(x) * inv_sqrt_2;
    float t = 1.0f / (1.0f + 0.3275911f * abs_x);
    float poly = (((((1.061405429f * t - 1.453152027f) * t) + 1.421413741f) * t
            - 0.284496736f) * t + 0.254829592f) * t;
    float y = 1.0f - poly * expf(-abs_x * abs_x);
    return x >= 0.0f ? 0.5f * (1.0f + y) : 0.5f * (1.0f - y);
}

PM_EXPORT void pm_vec_mul(const float* a, const float* b, float* out, int32_t len) {
    for (int32_t i = 0; i < len; i++) {
        out[i] = a[i] * b[i];
    }
}

PM_EXPORT double pm_vec_sum(const float* a, int32_t len) {
    double sum = 0.0;
    for (int32_t i = 0; i < len; i++) {
        sum += (double) a[i];
    }
    return sum;
}

PM_EXPORT double pm_dot_product(const float* a, const float* b, int32_t len) {
    double sum = 0.0;
    for (int32_t i = 0; i < len; i++) {
        sum += (double) a[i] * (double) b[i];
    }
    return sum;
}

PM_EXPORT void pm_portfolio_payoff(const float* spots, const float* strikes, const int32_t* is_put, float* out_payoffs, int32_t len) {
    for (int32_t i = 0; i < len; i++) {
        float diff = is_put[i] ? (strikes[i] - spots[i]) : (spots[i] - strikes[i]);
        out_payoffs[i] = diff > 0.0f ? diff : 0.0f;
    }
}

PM_EXPORT void pm_black_scholes_batch(
        const float* spots, const float* strikes, const float* rates,
        const float* vols, const float* times, const float* divs,
        const int32_t* is_put, float* out_prices, int32_t len) {
    for (int32_t i = 0; i < len; i++) {
        float s = spots[i];
        float k = strikes[i];
        float r = rates[i];
        float vol = vols[i];
        float t = times[i];
        float q = divs[i];
        float sqrt_t = sqrtf(t);
        float vol_sqrt_t = vol * sqrt_t;
        float d1 = (logf(s / k) + (r - q + 0.5f * vol * vol) * t) / vol_sqrt_t;
        float d2 = d1 - vol_sqrt_t;
        float disc_s = s * expf(-q * t);
        float disc_k = k * expf(-r * t);
        float call = disc_s * pm_norm_cdf(d1) - disc_k * pm_norm_cdf(d2);
        out_prices[i] = is_put[i] ? (call - disc_s + disc_k) : call;
    }
}
