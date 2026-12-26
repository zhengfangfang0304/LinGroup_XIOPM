# synSPT Synthetic Data Generator

synSPT 是面向 ImageJ/Fiji 的单粒子追踪（Single Particle Tracking，SPT）合成显微数据生成插件。
当前 Maven 模块包含全部插件运行时代码，构建和运行均无需引用外部参考数学库。

## 程序构建与安装（Build and Installation）

**用户只需安装一个 JAR 文件，无需单独安装 Apache Commons Math，也不需要依赖 TrackMate。**

### 从源码构建

项目兼容 Java 8。Maven 编译器的 `source` 和 `target` 均设为 `1.8`，源码编码为 UTF-8。
使用 JDK 8 或支持 Java 8 编译目标的较新 JDK，并在 `pom.xml` 所在目录运行 Maven。

```bash
# 清理并运行测试
mvn clean test

# 清理、运行测试并打包
mvn clean package
```

打包成功后，最终插件为 `target/synSPT-2.0.0-SNAPSHOT.jar`。
`target/original-synSPT-2.0.0-SNAPSHOT.jar` 是合并依赖前的中间产物，请勿安装。

> **当前测试状态**
>
> `ExportConfig` 默认启用高级输出，但 `ExportConfigTest` 和
> `DatasetExporterTest` 中各有一项测试仍假定默认关闭。两项断言失败会阻止常规打包。
> 如仅需检查构建产物，可运行 `mvn clean package -DskipTests`。该命令会跳过测试。

### 安装到 Fiji/ImageJ

1. 关闭 Fiji/ImageJ，将最终插件 JAR 复制到安装目录下的 `plugins/` 文件夹。
2. 将复制的文件重命名为 `synSPT_2.0.0-SNAPSHOT.jar`。ImageJ 1.x 扫描插件 JAR 时要求文件名包含下划线。目录中只保留一份 synSPT 插件。
3. 重新启动 Fiji/ImageJ，按下方菜单路径打开插件。

### 依赖管理

Maven 根据 `pom.xml` 解析依赖。

- ImageJ 1.x（`net.imagej:ij:1.54p`）的作用域为 `provided`，运行时由 Fiji/ImageJ 提供。
- Apache Commons Math 3.6.1 由 Maven Shade Plugin 在 `package` 阶段合并到最终 JAR，并将 `org.apache.commons.math3` 重定位到插件私有命名空间 `io.github.zhengfangfang0304.synspt.internal.commonsmath3`。
- JUnit 4.13.2 仅用于测试，不随插件分发。

## Fiji 入口

```text
Fiji
└── Plugins
    └── synSPT
        └── Synthetic Data Generator
```

GUI 显示：Resolution、Frames、Particle Number、Pixel Size（µm/pixel）、
Frame Rate（fps）、SNR、Spot Shape，以及 Brownian Motion、Directed Motion、
Confined Diffusion、Fractional Brownian Motion、Continuous-Time Random Walk、
Lévy Walk、Scaled Brownian Motion、Annealed Transient Time Motion、Immobile Motion
和 Multi-state Motion 共十个模型复选框。九种基础模型包含八种动态模型和 IMMOBILE；
Multi-state Motion 是独立的组合模型。
程序根据内部配置生成模型比例、运动参数、PSF 大小和亮度分布，基础界面不提供这些设置。

界面以帧每秒（fps）接收帧率。程序按 `frameIntervalSeconds = Δt = 1 / frameRate` 换算帧间隔。
例如，30 fps 对应 `Δt = 1/30 s`。运动模型和 ImagePlus 时间标定均使用以秒为单位的 `Δt`。

主窗口左下角提供 `README` 按钮，可直接打开随插件 JAR 分发的离线英文用户指南；
该帮助窗口不依赖浏览器、网络或源码目录。

## 架构与数据流

```text
SimulationFormPanel
        ↓
SimulationConfig (user request)
        ↓
SimulationPlanFactory
        ├─ RandomMotionCompositionGenerator + DirichletSampler
        ├─ CompositionMotionAssigner + 9 basic-model parameter samplers
        ├─ MultiStateGenerator + ChangePointGenerator (8 dynamic candidates)
        ├─ ParticleAppearanceParameterGenerator
        └─ SnrNoiseCalibrator
        ↓
SimulationPlan (realized composition, particles, parameters, calibration)
        ↓
DefaultSimulationEngine → MotionModelFactory → ParticleTrack → Scene
        ↓
CompositeOpticalRenderer
        ├─ CircularGaussianPsfRenderer
        └─ EllipticalGaussianPsfRenderer
        ↓
ExpectedPhotonFrame
        ↓
CameraNoiseModel (Poisson + physical read noise + gain/offset)
        ↓
CameraFrame → ImageStack → ImagePlus
        ↓
DatasetExporter
```

主要包及职责：

```text
config    用户请求、分布范围、composition 和隐藏内部配置
motion    九种基础模型（含固定 IMMOBILE）、Multi-state 组合运动及状态参数
particle  粒子级模型分配、粒子定义、Trajectory 和 ParticleTrack
scene     视野、轨迹生成和反射边界
optical   逐粒子 PSF/亮度、期望光子渲染
noise     SNR 校准、Poisson 和相机量化
image     ImageJ ImagePlus 构建与显示 LUT
engine    SimulationPlan 和端到端编排
export    TIFF、ground truth CSV、metadata JSON 事务导出
gui       Simulation-only Swing 界面
```

## 运动模型与随机参数

每个粒子使用独立的参数种子；运动模型只消费已经确定的 `MotionParameters`，轨迹
随机流与参数随机流相互独立。尺度参数默认采用对数均匀分布，指数和几何参数默认采用均匀分布。范围集中在 `MotionParameterDistributionConfig`：

| 模型 | 数学实现 | 默认随机范围 |
| --- | --- | --- |
| Brownian | `Δx = sqrt(2DΔt)ξ` | `D ∈ [0.01, 5.0] µm²/s` |
| Directed | Brownian + constant drift | `D ∈ [0.001, 0.5]`, `v ∈ [0.2, 8.0] µm/s`, direction `∈ [0,2π)` |
| Confined | 圆形拒绝反射边界 | `D ∈ [0.01,1.0]`, `R ∈ [0.05,0.5] µm`, 100 substeps/frame |
| FBM | Davies–Harte，失败时 Hosking | `H ∈ [0.1,0.9]`, `K_H ∈ [0.01,1.0]` |
| CTRW | Pareto waiting + Gaussian jump | `α ∈ [0.2,0.9]`, `D ∈ [0.01,1.0]`, `τ₀/Δt ∈ [0.5,3.0]` |
| Lévy Walk | coupled finite-speed flights | `σ ∈ [1.1,1.9]`, `v ∈ [0.2,5.0] µm/s`, `τ₀/Δt ∈ [0.5,3.0]` |
| SBM | deterministic time change | `α ∈ [0.2,1.8]`, `Kα ∈ [0.01,1.0]` |
| ATTM | `α=σ/γ`, `σ<γ<σ+1` | `σ ∈ [0.5,1.5]`, `γ-σ ∈ [0.05,0.95]`, `Dmax ∈ [0.02,1.0]`, `τ₀/Δt ∈ [0.5,3.0]` |
| IMMOBILE（Immobile / Stationary Particle） | `D=0`，`x(t+Δt)=x(t)`，`y(t+Δt)=y(t)` | 固定状态，无扩散参数采样 |
| Multi-state Motion | 2–5 个动态运动状态连续拼接 | 状态从前八种动态模型中选择；IMMOBILE 不属于内部状态候选 |

### IMMOBILE（Immobile / Stationary Particle）

IMMOBILE 模拟固定在空间某一位置、不发生真实扩散的粒子。理想固定粒子的理论扩散系数为
`D = 0`，且 `x(t + Δt) = x(t)`、`y(t + Δt) = y(t)`；真实轨迹由重复的相同位置构成。
当前项目没有对真实坐标添加定位误差；成像噪声会影响像素，但不会让 ground-truth 位置抖动。
该模型适用于固定荧光探针、表面结合粒子、固定参考标记物，以及单粒子追踪分析中的静止状态对照。

![IMMOBILE stationary-particle example trajectory](src/main/resources/readme-images/Immobile.png)

`FBM` 是当前模块的独立实现。它仅复用参考库中经核对的数学思想，没有源码调用、
类路径依赖或构建耦合。

## 随机模型组成

用户选择参与模拟的模型，`MotionWeightRegistry` 保存先验权重。
`RandomMotionCompositionGenerator` 为每个已选模型计算 Dirichlet 分布参数。

```text
alpha_i = concentration × selected_weight_i / selected_weight_sum
```

`concentration` 默认为 8。每次点击 `Generate` 时，程序使用独立的随机种子生成模型比例。
配置和根种子相同时，可复现模型比例、粒子分配、参数、轨迹、成像和噪声。

`CompositionMotionAssigner` 使用最大余数法将比例转换为粒子数，总数严格等于 `Particle Number`，
再用独立的分配种子打乱粒子顺序。未选模型不参与粒子分配。
当粒子数不少于已选模型数时，每个已选模型至少分配一个粒子。

普通粒子的单个基础状态覆盖完整轨迹。Multi-state 粒子包含 2–5 个连续状态，
每段从八种动态基础模型中选择一种，并独立采样该模型的参数。相邻段允许重复同一模型，但重复概率较低。
程序采用类似 Dirichlet 分布的随机划分方法确定切换点，默认最短段长为 10 帧。
帧数不足时自动缩短最短段长，所有状态段仍覆盖完整轨迹。

## 逐粒子显微成像

每次模拟统一使用圆形或椭圆形高斯点扩散函数（PSF）。
`ParticleAppearanceParameterGenerator` 在创建粒子时采样外观参数，粒子的 PSF 几何参数和亮度权重在整条轨迹上保持不变。

- `Circular Gaussian` 的 `SMALL`、`MEDIUM`、`LARGE` 三类标准差范围依次为 `[1.2, 1.5]`、`[1.6, 2.0]`、`[2.0, 2.5]` 像素。
- `Elliptical Gaussian` 的长轴标准差采用相同范围，短轴与长轴之比为 `[0.60, 0.70]`，旋转角为 `[0, π)` 弧度。
- PSF 截断半径为 `5 × max(sigma_x, sigma_y)`。
- 原始亮度权重按对数均匀分布在 `[1000, 5000]` 内采样，默认与 PSF 尺寸弱正相关。程序按样本中位数归一化权重，再根据目标 SNR 标定光子预算。

圆形 PSF 使用误差函数做像素面积解析积分；椭圆 PSF 使用旋转 Gaussian 的子像素积分。
视野外光子自然裁剪。期望光子先叠加背景，再进行 Poisson shot-noise 采样。

## SNR 和相机噪声

`NoiseConfig` 中的目标 SNR 默认为 10.0。峰值像素信噪比（Peak Pixel SNR）定义为
`R = A / sqrt(A + B + σr²)`，其中 `A = P × peakWeight` 是 PSF 最亮像素的
粒子信号，`B` 是每像素背景光子数，`σr` 是换算到 photon 等效单位的读出噪声。
`SnrNoiseCalibrator` 固定背景、读出噪声、增益和 PSF，通过闭式反解与二分搜索
确定全局光子缩放系数，使各粒子预测 SNR 的中位数达到目标值。相机阶段只模拟泊松散粒噪声和读出噪声。
若目标 SNR 超过当前位深和相机参数允许的上限，程序会在生成前拒绝该请求。

## 输出

选择已有的可写输出目录后，每次点击 `Generate` 都会在模拟开始前创建独立的运行目录。
当前 `ExportConfig.defaultExport()` 默认启用高级输出。成功运行后，目录内有三个主文件和一个包含三个 CSV 文件的 `advanced/` 子目录。

```text
synSPT-output/
└── 20260915_084501_BROWNIAN_seed12345/
    ├── simulation.tif
    ├── trajectory.csv
    ├── metadata.json
    └── advanced/
        ├── trajectory_states.csv
        ├── particle_properties.csv
        └── trajectory_segments.csv
```

`run_id` 使用本地开始时间，格式为 `YYYYMMDD_HHmmss_MODEL_seedSEED`。

只选择一个模型时使用该模型枚举名（包括 `MULTI_STATE`）；选择多个模型时统一使用 `MIXED`。
同名目录或文件已存在时，原子创建自动尝试 `_2`、`_3` 等后缀，绝不覆盖旧数据。
若运行失败或取消，程序保留已创建的目录以避免重复使用该标识，并清理临时导出文件。
使用 `run_id + particle_id` 可定位某次模拟中单个粒子的完整轨迹。

所有文件先写入临时位置，再以 `CREATE_NEW` 模式提交。提交失败时只回滚本次创建的文件并清理临时文件，旧文件保持不变。

### 图像栈（`simulation.tif`）

ImagePlus 保留原始 8 位或 16 位 ADU 像素值。显示查找表（LUT）使用整个图像栈的实际无符号像素范围，不改写 TIFF 数据或轨迹真值。

### 逐帧轨迹（`trajectory.csv`）

```text
particle_id,frame,time_s,x_um,y_um,segment_id,motion_type,is_change_point,motion_parameters,fluorescence_state,is_emitting,expected_signal_photons
```

单状态和 Multi-state 统一使用上述十二列。`time_s = frame * frameIntervalSeconds`；
`x_um,y_um` 是最终用于图像生成的真实坐标。`segment_id` 在每个粒子内从 0 开始，
`motion_type` 为当前段的基础模型。只有非初始段的第一帧标记 `is_change_point=true`，
相邻段模型相同但参数改变时也如此。第 0 帧始终为 `false`。
`motion_parameters` 保存带单位的实际段参数，例如 `D=1.0 um^2/s`，采用标准 CSV 转义。
`fluorescence_state` 为曝光开始时的 `ON`、`OFF` 或 `BLEACHED`；`is_emitting` 对应为 1 或 0；
`expected_signal_photons` 是该帧粒子的发射光子预算，OFF/BLEACHED 时为 0。

### 模拟元数据（`metadata.json`）

`schema_version` 为 `11.0`。顶层字段包括与运行目录名一致的 `run_id`、`selected_motion_models`、
带时区的 `started_at` 和根种子 `root_seed`（原名 `random_seed`）。
根种子为有符号 64 位整数，读取时应避免转换为会损失精度的浮点数。

元数据还记录模型组成、运动与外观参数分布、光斑形状、相机参数、噪声与 SNR 标定、
坐标约定、Multi-state 生成规则、每个粒子的随机种子和状态段，以及本次实际输出的文件。
`realized_snr` 是各粒子在参考位置的理论预测 SNR 的中位数，与含噪图像的实测 SNR 有别。

#### 粒子外观真值（Particle Appearance Ground Truth）

`metadata.json` 的 `particles` 数组按粒子记录以下字段，可通过 `particle_id` 与逐帧轨迹关联。

| 字段 | 物理含义 |
| --- | --- |
| `psf_shape`、`psf_size_class` | PSF 形状和尺寸类别（`SMALL`、`MEDIUM`、`LARGE`）。 |
| `psf_support_radius_pixels` | PSF 截断半径，单位为像素。 |
| `sigma_x`、`sigma_y` | PSF 局部两轴的高斯标准差，`sigma_unit` 为 `pixel`。`sigma_x_pixels`、`sigma_y_pixels` 分别保存相同的值。 |
| `aspect_ratio` | 短轴与长轴之比，即 `sigma_y / sigma_x`，圆形 PSF 为 1。 |
| `rotation_angle` | PSF 旋转角，`rotation_angle_unit` 为 `rad`。`rotation_radians` 保存相同的值。 |
| `brightness_weight` | 标定前的原始亮度权重。 |
| `relative_brightness` | 原始权重除以本次模拟所有粒子亮度权重的中位数，无量纲。 |
| `emitter_photons_per_frame` | 经 SNR 标定后，粒子处于发光状态时每帧的期望发射光子数。 |

### 高级输出（`advanced/`）

`ExportConfig.advancedExport()` 也会启用以下三个文件。

`advanced/trajectory_states.csv`：

```text
particle_id,state_id,motion_type,start_frame,end_frame,parameters
```

每行表示一个连续状态区间。独立粒子的状态可以是九种基础模型之一；Multi-state
粒子的状态只来自八种动态模型，IMMOBILE 不进入 Multi-state 状态池。Multi-state 是粒子级
组合标识，不作为状态内部的位移方程。相邻状态即使使用同一种模型，也具有独立参数。

`advanced/particle_properties.csv`：

```text
particle_id,brightness_photons_per_frame,psf_shape,psf_size_class,radius_pixels,sigma_x_pixels,sigma_y_pixels,rotation_radians,motion_parameters
```

`advanced/trajectory_segments.csv`：

```text
particle_id,start_frame,end_frame,motion_state
```
