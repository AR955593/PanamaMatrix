# Financial Mathematics

## Black-Scholes-Merton Model
With continuous dividend yield $q$, spot $S$, strike $K$, risk-free rate $r$, volatility $\sigma$, and time to expiration $T$:
- $d_1 = \frac{\ln(S/K) + (r - q + \frac{1}{2}\sigma^2)T}{\sigma\sqrt{T}}$
- $d_2 = d_1 - \sigma\sqrt{T}$
- $C = S e^{-qT}\Phi(d_1) - K e^{-rT}\Phi(d_2)$
- $P = K e^{-rT}\Phi(-d_2) - S e^{-qT}\Phi(-d_1)$
- Put-Call Parity: $C - P = S e^{-qT} - K e^{-rT}$

## Analytical Greeks & Conventions
- **Delta ($\Delta$):** $\partial V / \partial S$ (Call: $e^{-qT}\Phi(d_1)$, Put: $e^{-qT}(\Phi(d_1)-1)$)
- **Gamma ($\Gamma$):** $\partial^2 V / \partial S^2 = \frac{e^{-qT}\phi(d_1)}{S\sigma\sqrt{T}}$
- **Theta ($\Theta$):** $\partial V / \partial t$, reported both **annual** (per year) and **daily** ($\Theta_{\text{annual}} / 365$)
- **Vega ($\nu$):** $\partial V / \partial \sigma$, reported both **per unit** (100% vol move) and **per 1%** ($0.01$ vol move)
- **Rho ($\rho$):** $\partial V / \partial r$, reported both **per unit** and **per 1%** ($0.01$ rate move)

## Portfolio Risk Aggregation
For $N$ instruments with quantity $q_i$ (signed for long/short) and contract multiplier $m_i$:
$$\text{Aggregate Risk} = \sum_{i=1}^{N} \text{Greek}_i \cdot q_i \cdot m_i$$
