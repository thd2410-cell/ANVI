from roboflow import Roboflow
rf = Roboflow(api_key="YOUR API KEY")
project = rf.workspace("bados-workspace").project("anvi_cheating_detection")
version = project.version(VERSION)
dataset = version.download("yolo26")