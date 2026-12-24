; VaultLedger Windows x64 Inno Setup Script
; Generates a professional Windows Setup installer (VaultLedger_Setup_v10.10.0.exe)

[Setup]
AppId={{8E9B7D12-4F6A-4A3E-9C1B-2E7F0A5D1060}
AppName=VaultLedger
AppVersion=10.10.0
AppPublisher=Mengi Data Ltd
AppPublisherURL=https://github.com/mengikimaro-debug/mengi-data
DefaultDirName={autopf}\VaultLedger
DefaultGroupName=VaultLedger
AllowNoIcons=yes
SetupIconFile=assets\vaultledger.ico
UninstallDisplayIcon={app}\VaultLedger.exe
OutputDir=target\release
OutputBaseFilename=VaultLedger_Setup_v10.10.0
Compression=lzma2
SolidCompression=yes
WizardStyle=modern
ArchitecturesInstallIn64BitMode=x64compatible
CloseApplications=yes
RestartApplications=yes

[Languages]
Name: "english"; MessagesFile: "compiler:Default.isl"

[Files]
Source: "target\release\VaultLedger.exe"; DestDir: "{app}"; Flags: ignoreversion
Source: "target\release\*.dll"; DestDir: "{app}"; Flags: ignoreversion skipifsourcedoesntexist

[Icons]
Name: "{group}\VaultLedger"; Filename: "{app}\VaultLedger.exe"; IconFilename: "{app}\VaultLedger.exe"; AppUserModelID: "MengiData.VaultLedger.Desktop"
Name: "{group}\{cm:UninstallProgram,VaultLedger}"; Filename: "{uninstallexe}"
Name: "{autodesktop}\VaultLedger"; Filename: "{app}\VaultLedger.exe"; IconFilename: "{app}\VaultLedger.exe"; AppUserModelID: "MengiData.VaultLedger.Desktop"; Tasks: desktopicon

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"

[Run]
Filename: "{app}\VaultLedger.exe"; Description: "{cm:LaunchProgram,VaultLedger}"; Flags: nowait postinstall skipifsilent
