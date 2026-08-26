# Single-Image Synthetic Dataset Generation and Face Classification

Authorized academic project for Computer Systems Security (CS402M).

## Team

- CS23B059 — Koppala Stanycletus
- CS23B004 — Amar Gupta

## Overview

This project investigates whether a face classification model can be trained using only one reference image per identity.

The dataset contains two classes:

- **Class A** — authenticated user
- **Class B** — target identity

Synthetic variations were generated from the reference images using Stable Diffusion v1.5, followed by face detection, alignment, conventional image augmentation, and dataset splitting. An EfficientNetV2-S binary classifier was then trained on the resulting dataset.

The trained model was exported to TensorFlow Lite for use in the Android application.

## Dataset

Each class starts from a single 512×512 RGB reference image.

The dataset generation pipeline produces 520 images per class, including the original reference image. After face detection, cropping, and augmentation, 500 images are retained for each class.

Final dataset:

| Split | Class A | Class B |
|---|---:|---:|
| Train | 400 | 400 |
| Validation | 50 | 50 |
| Test | 50 | 50 |
| **Total** | **500** | **500** |

The dataset uses an 80/10/10 train/validation/test split with random seed 42.

## Synthetic Image Generation

Synthetic variations were generated using:

- Stable Diffusion v1.5
- `img2img`
- DPM-Solver++ multistep scheduler
- 22 inference steps
- Guidance scale: 7.0
- Strength range: 0.22–0.42

The generation prompts vary:

- Scale
- Pose
- Lighting
- Clothing
- Background

A negative prompt was also used to reduce common generation artifacts.

## Face Detection and Alignment

Generated images were processed using the HOG face detector from the `face_recognition` / dlib stack.

Images without a detectable face or with a detected face smaller than 80 pixels were filtered.

Detected faces were:

1. Cropped with 35% padding.
2. Rescaled to 224×224 pixels.
3. Passed to the augmentation and dataset assembly stages.

## Conventional Augmentation

The augmentation pipeline uses:

- Horizontal flip — `p=0.5`
- Brightness/contrast jitter — limit `0.30`, `p=0.7`
- Rotation — ±15°, `p=0.6`
- Gaussian noise — variance range `(10,50)`, `p=0.5`
- Random gamma — `(80,120)`, `p=0.3`
- HSV jitter — `p=0.3`
- Gaussian blur — kernel 3–5, `p=0.2`
- JPEG recompression — quality 75–95, `p=0.3`

## Classification Model

The classifier uses **EfficientNetV2-S**, pretrained on ImageNet with the classification head removed.

The classification head is:

```text
Global Average Pooling
        ↓
Batch Normalization
        ↓
Dropout(0.4)
        ↓
Dense(256, ReLU)
        ↓
Dropout(0.3)
        ↓
Dense(1, sigmoid)
```

Input resolution: `224 × 224 × 3`

Batch size: `16`

### Training

Training was performed in two stages.

**Stage 1 — Frozen backbone**

- Optimizer: Adam
- Learning rate: `1e-3`
- Maximum epochs: 20

**Stage 2 — Partial fine-tuning**

- Upper 30% of the backbone unfrozen
- Optimizer: Adam
- Learning rate: `1e-5`
- Maximum epochs: 15

Both stages use early stopping based on validation AUC and learning-rate reduction on validation-loss plateaus.

## Results

On the synthetic test set containing 100 images:

- Accuracy: **100%**
- AUC: **1.00**
- Precision: **1.00** for both classes
- Recall: **1.00** for both classes
- F1: **1.00** for both classes
- Binary cross-entropy loss: **0.0009**

The model was also evaluated on independently captured real photographs to examine performance outside the synthetic data distribution.

## Limitations

The perfect synthetic test performance should not be interpreted as proof of real-world robustness.

Potential issues include:

- Diffusion-model artifacts
- Background and clothing shortcuts
- Similar generator characteristics across dataset splits
- Limited variation from having only one reference image per identity
- Distributional differences between synthetic and real photographs
- Changes in lighting, cameras, facial hair, makeup, aging, occlusion, and motion blur

An independent real-image evaluation was therefore also performed.

## Android Application

The trained TensorFlow Lite model is used by the Android face-authentication application.

The Android application is maintained separately in the `app` branch.

The application implements two authentication paths:

- **Class A:** authentication success flow
- **Class B:** security-response simulation

The application is intended for the controlled course-project environment described in the assignment.

## Repository Structure

```text
main
│
├── README.md
├── dataset/
│   ├── class_a/
│   ├── class_b/
│   ├── train/
│   ├── validation/
│   └── test/
│
└── model/
    └── model files and related materials

app
└── Android application
```

## References

- Tan, M. and Le, Q. V. — EfficientNetV2: Smaller Models and Faster Training. ICML, 2021.
- Rombach et al. — High-Resolution Image Synthesis with Latent Diffusion Models. CVPR, 2022.
- Ho, J., Jain, A., and Abbeel, P. — Denoising Diffusion Probabilistic Models. NeurIPS, 2020.
- King, D. E. — Dlib-ml: A Machine Learning Toolkit. JMLR, 2009.
- Schroff et al. — FaceNet: A Unified Embedding for Face Recognition and Clustering. CVPR, 2015.
- Deng et al. — ArcFace: Additive Angular Margin Loss for Deep Face Recognition. CVPR, 2019.
- Shorten and Khoshgoftaar — A Survey on Image Data Augmentation for Deep Learning. Journal of Big Data, 2019.
- Verdoliva — Media Forensics and Deepfakes: An Overview. IEEE JSTSP, 2020.
- Liu et al. — Learning Deep Models for Face Anti-Spoofing: Binary or Auxiliary Supervision. CVPR, 2018.

## Disclaimer

This repository is an authorized academic project developed for Computer Systems Security (CS402M) in a controlled environment.
