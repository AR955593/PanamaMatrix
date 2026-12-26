#ifndef PANAMAMATRIX_MATH_H
#define PANAMAMATRIX_MATH_H

#include <stdint.h>

#ifdef _WIN32
#define PM_EXPORT __declspec(dllexport)
#else
#define PM_EXPORT __attribute__((visibility("default")))
#endif

#ifdef __cplusplus
extern "C" {
#endif

PM_EXPORT void pm_vec_mul(const float* a, const float* b, float* out, int32_t len);
PM_EXPORT double pm_vec_sum(const float* a, int32_t len);
PM_EXPORT double pm_dot_product(const float* a, const float* b, int32_t len);
PM_EXPORT void pm_portfolio_payoff(const float* spots, const float* strikes, const int32_t* is_put, float* out_payoffs, int32_t len);
PM_EXPORT void pm_black_scholes_batch(
        const float* spots, const float* strikes, const float* rates,
        const float* vols, const float* times, const float* divs,
        const int32_t* is_put, float* out_prices, int32_t len);

#ifdef __cplusplus
}
#endif

#endif
