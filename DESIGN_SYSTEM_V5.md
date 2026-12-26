# PanamaMatrix V5.0 Design System

## Color System

### Dark Theme (Default — Graphite & Copper)
- Background: `#141414` | Surface: `#202020` | Elevated: `#292929`
- Primary: `#D99A6C` (Button text: `#141414`) | Secondary: `#A8B5C4`
- Text Primary: `#F5F1EB` | Text Secondary: `#A3A3A3`
- Border: `#383838` | Selected Container: `#30251F`
- Success: `#86B99A` | Error: `#E57373` | Warning: `#E5B76B`

### Light Theme (Porcelain & Copper)
- Background: `#F7F6F3` | Surface: `#FFFFFF` | Elevated: `#EEECE8`
- Primary: `#995C36` (Button text: `#FFFFFF`) | Secondary: `#526170`
- Text Primary: `#191919` | Text Secondary: `#666666`
- Border: `#DCD9D4` | Selected Container: `#F0E2D6`
- Success: `#287A50` | Error: `#B42332` | Warning: `#916017`

## Typography (Inter + Tabular Monospace)
- **Bundled Font:** `res/font/inter_variable.ttf` (`res/font/inter.xml`, OFL 1.1 license in `res/font/INTER_OFL_LICENSE.txt`)
- Brand title: `22sp` Bold | Screen heading: `26sp` Bold | Section: `18sp` Bold | Card: `16sp` Bold | Financial result: `32sp` Monospace `tnum` | Body: `14sp` | Input/Meta: `13sp` | Bottom Nav: `11sp`

## Layout & Motion
- Spacing: `4/8/12/16/20/24/32dp` (`20dp` horizontal screen padding, `12dp` card radius, `10dp` input/button radius, `48dp` min touch targets).
- Motion (`MotionHelper.java`): Respects `ValueAnimator.areAnimatorsEnabled()` — 240ms card reveal, 450ms financial count-up, fade fragment transitions.
