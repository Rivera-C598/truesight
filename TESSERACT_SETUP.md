# Tesseract OCR Installation Guide for Windows

## Manual Installation (Recommended)

### Step 1: Download Tesseract
1. Go to: https://github.com/UB-Mannheim/tesseract/wiki
2. Download the latest Windows installer (e.g., `tesseract-ocr-w64-setup-5.3.3.20231005.exe`)

### Step 2: Install Tesseract
1. Run the installer
2. **Important**: During installation, note the installation path (usually `C:\Program Files\Tesseract-OCR`)
3. Make sure to select "English" language data during installation

### Step 3: Set Environment Variable (Optional)
Add Tesseract to your system PATH:
1. Right-click "This PC" → Properties → Advanced system settings
2. Click "Environment Variables"
3. Under "System variables", find "Path" and click "Edit"
4. Click "New" and add: `C:\Program Files\Tesseract-OCR`
5. Click OK on all dialogs

### Step 4: Configure TrueSight (if needed)
If the default setup doesn't work, you can set the tessdata path in `OCRService.java`:

```java
tesseract.setDatapath("C:/Program Files/Tesseract-OCR/tessdata");
```

## Automated Installation (Advanced)

For automated installation, you can use Chocolatey (Windows package manager):

### Install Chocolatey first:
1. Open PowerShell as Administrator
2. Run:
```powershell
Set-ExecutionPolicy Bypass -Scope Process -Force; [System.Net.ServicePointManager]::SecurityProtocol = [System.Net.ServicePointManager]::SecurityProtocol -bor 3072; iex ((New-Object System.Net.WebClient).DownloadString('https://community.chocolatey.org/install.ps1'))
```

### Install Tesseract:
```powershell
choco install tesseract -y
```

## Verify Installation

Open Command Prompt and run:
```cmd
tesseract --version
```

If you see version information, Tesseract is installed correctly!

## Note for TrueSight Users

Even without Tesseract installed, TrueSight will work! The app uses **fallback mock data** when OCR fails, so you can still:
- Upload DTR images
- Review and edit the data
- Save records to the database

The OCR feature is optional and only needed if you want automatic text extraction from images.
