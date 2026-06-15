# How to Put This on GitHub

Follow these steps to publish the project under your own GitHub account.

## One-time setup

1. Create a free account at github.com if you do not have one.
2. Install Git from https://git-scm.com/downloads and confirm it works by running `git --version` in a terminal.
3. Set your identity so commits carry your name:

   ```bash
   git config --global user.name "Udeh Mercylina Eyaofun"
   git config --global user.email "your-email@example.com"
   ```

## Publishing the project

1. On GitHub click the **+** icon (top right) then **New repository**.
2. Name it `soear-simulation`. Add a short description. Leave it without a README, .gitignore, or license — this project already has them.
3. Click **Create repository**. Keep the page open; it shows the remote URL you will need.

4. In a terminal, navigate into the project folder (the one containing `pom.xml`) and run:

   ```bash
   git init
   git add .
   git commit -m "Initial commit: SOEAR energy-aware scheduler simulation"
   git branch -M main
   git remote add origin https://github.com/YOUR-USERNAME/soear-simulation.git
   git push -u origin main
   ```

   Replace `YOUR-USERNAME` with your actual GitHub username.

5. Refresh the GitHub page. The code, README, and license will all be there.

## Notes

- The `.gitignore` already excludes the `target/` and `.idea/` folders, so only source code and project files get uploaded.
- Every commit you make will be attributed to the name and email you set in the one-time setup, which is what you want for a project on your CV.
- To make further changes later: edit files, then run `git add .`, `git commit -m "describe the change"`, and `git push`.
